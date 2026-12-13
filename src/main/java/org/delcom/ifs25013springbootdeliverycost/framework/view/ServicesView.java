package org.delcom.ifs25013springbootdeliverycost.framework.view;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25013springbootdeliverycost.adapter.presenter.ShippingPresenter;
import org.delcom.ifs25013springbootdeliverycost.adapter.storage.FileStorage;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ServiceSort;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShippingService;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.DomainException;
import org.delcom.ifs25013springbootdeliverycost.framework.auth.AuthSession;
import org.delcom.ifs25013springbootdeliverycost.usecase.ServiceForm;
import org.delcom.ifs25013springbootdeliverycost.usecase.ShippingServiceUseCase;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Katalog kurir dan layanan beserta tarifnya. Semua pengguna dapat melihat; admin dapat mengelola.
 */
@Route(value = "services", layout = MainLayout.class)
@PageTitle("Katalog Layanan - DeliveryCost")
public class ServicesView extends Div {

    private final ShippingServiceUseCase serviceUseCase;
    private final ShippingPresenter presenter;
    private final FileStorage fileStorage;
    private final boolean admin;

    private final TextField searchField = new TextField();
    private final Select<ServiceSort> sortSelect = new Select<>();
    private final Paragraph statusLabel = new Paragraph();
    private final Div cards = new Div();

    public ServicesView(ShippingServiceUseCase serviceUseCase, ShippingPresenter presenter, FileStorage fileStorage) {
        this.serviceUseCase = serviceUseCase;
        this.presenter = presenter;
        this.fileStorage = fileStorage;
        this.admin = AuthSession.currentUser().map(user -> user.isAdmin()).orElse(false);

        addClassName("dc-page");

        String subtitle = admin
                ? "Kelola kurir, layanan, dan tarif. Layanan yang masih dipakai estimasi tidak dapat dihapus."
                : "Daftar kurir dan layanan beserta tarifnya. Tarif dikelola oleh admin.";
        Div head;
        if (admin) {
            Button addButton = new Button("Tambah Layanan", VaadinIcon.PLUS.create(), event -> openForm(null));
            addButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            head = UiKit.pageHeader(VaadinIcon.TRUCK.create(), "Katalog Layanan Pengiriman", subtitle, addButton);
        } else {
            head = UiKit.pageHeader(VaadinIcon.TRUCK.create(), "Katalog Layanan Pengiriman", subtitle);
        }

        cards.addClassName("dc-service-grid");
        statusLabel.addClassName("dc-muted");

        Div card = new Div(buildToolbar(), statusLabel, cards);
        card.addClassName("dc-card");
        card.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "0.7rem");
        add(head, card);

        refresh();
    }

    private Div buildToolbar() {
        searchField.setPlaceholder("Cari kurir atau layanan...");
        searchField.getElement().setAttribute("aria-label", "Cari kurir atau layanan");
        searchField.setPrefixComponent(VaadinIcon.SEARCH.create());
        searchField.setClearButtonVisible(true);
        searchField.setWidthFull();
        searchField.addKeyPressListener(Key.ENTER, event -> refresh());
        searchField.addValueChangeListener(event -> {
            if (event.isFromClient() && (event.getValue() == null || event.getValue().isBlank())) {
                refresh();
            }
        });

        sortSelect.setItems(ServiceSort.values());
        sortSelect.setItemLabelGenerator(ServiceSort::label);
        sortSelect.setValue(ServiceSort.NAME_ASC);
        sortSelect.setWidth("15rem");
        sortSelect.setAriaLabel("Urutan layanan");
        sortSelect.addValueChangeListener(event -> {
            if (event.isFromClient()) {
                refresh();
            }
        });

        Div searchBox = new Div(searchField);
        searchBox.addClassName("grow");
        Button searchButton = new Button("Cari", VaadinIcon.SEARCH.create(), event -> refresh());

        Div toolbar = new Div(searchBox, sortSelect, searchButton);
        toolbar.addClassName("dc-toolbar");
        return toolbar;
    }

    // ------------------------------------------------------------------
    // Daftar kartu layanan
    // ------------------------------------------------------------------

    private void refresh() {
        String keyword = searchField.getValue() == null ? "" : searchField.getValue().trim();
        ServiceSort sort = sortSelect.getValue() == null ? ServiceSort.NAME_ASC : sortSelect.getValue();
        List<ShippingService> services = serviceUseCase.list(keyword, sort);
        List<ShippingService> everything = serviceUseCase.list("", ServiceSort.NAME_ASC);

        long cheapestPerKg = everything.stream().mapToLong(item -> item.tariff().pricePerKg()).min().orElse(0L);
        int fastestDays = everything.stream().mapToInt(item -> item.tariff().estimatedDays()).min().orElse(0);
        int largestCapacity = everything.stream().mapToInt(item -> item.tariff().maxWeightKg()).max().orElse(0);

        cards.removeAll();
        for (ShippingService service : services) {
            cards.add(createCard(service, cheapestPerKg, fastestDays, largestCapacity));
        }
        ShippingServiceUseCase.Summary summary = serviceUseCase.summary();
        statusLabel.setText(services.isEmpty()
                ? "Tidak ada layanan yang cocok."
                : services.size() + " layanan ditampilkan · total " + summary.totalServices()
                + " layanan dari " + summary.totalCouriers() + " kurir");
    }

    private Div createCard(ShippingService service, long cheapestPerKg, int fastestDays, int largestCapacity) {
        Div header = UiKit.courierBadge(
                service.courier(), service.serviceName(), service.imagePath(), presenter.initials(service.courier()));

        Div tags = new Div();
        tags.addClassName("dc-service-tags");
        if (service.tariff().pricePerKg() == cheapestPerKg) {
            tags.add(UiKit.iconBadge(UiKit.icon("piggy-bank"), "Termurah", "green"));
        }
        if (service.tariff().estimatedDays() == fastestDays) {
            tags.add(UiKit.iconBadge(UiKit.icon("flash"), "Tercepat", "orange"));
        }
        if (service.tariff().maxWeightKg() == largestCapacity) {
            tags.add(UiKit.iconBadge(UiKit.icon("cube"), "Muatan terbesar", "blue"));
        }
        Div top = new Div(header, tags);
        top.addClassName("dc-service-top");

        Span price = new Span(presenter.formatPricePerKg(service));
        price.addClassName("dc-service-price");

        Div facts = new Div(
                fact(VaadinIcon.COINS, "Tarif dasar " + presenter.formatMoney(service.tariff().baseFee())),
                fact(VaadinIcon.SCALE, "Maksimal " + presenter.formatKg(service.tariff().maxWeightKg())),
                fact(VaadinIcon.STOPWATCH, "Estimasi " + presenter.formatDays(service.tariff().estimatedDays()))
        );
        facts.addClassName("dc-service-facts");

        Div samples = new Div(sample(service, 1), sample(service, 5), sample(service, 10));
        samples.addClassName("dc-service-sample");

        Button calculate = new Button("Hitung dengan layanan ini", VaadinIcon.CALC.create(), event ->
                UI.getCurrent().navigate("", QueryParameters.simple(Map.of("service", String.valueOf(service.id())))));
        calculate.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_PRIMARY);
        Div actions = new Div(calculate);
        actions.addClassName("dc-service-actions");

        if (admin) {
            Button edit = new Button("Ubah", VaadinIcon.EDIT.create(), event -> openForm(service));
            Button delete = new Button("Hapus", VaadinIcon.TRASH.create(), event -> openDeleteDialog(service));
            edit.addThemeVariants(ButtonVariant.LUMO_SMALL);
            delete.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR);
            actions.add(edit, delete);
        }

        Div card = new Div(top, price, facts, samples, actions);
        card.addClassName("dc-service-card");
        card.getStyle().set("--dc-accent", UiKit.colorFor(service.courier()));
        return card;
    }

    /** Contoh biaya untuk {@code kg} kilogram (tanpa asuransi); "-" bila melebihi batas berat layanan. */
    private Div sample(ShippingService service, int kg) {
        Span label = new Span(kg + " kg");
        label.addClassName("dc-sample-kg");
        boolean allowed = kg <= service.tariff().maxWeightKg();
        Span value = new Span(allowed
                ? presenter.formatMoney(service.tariff().baseFee() + service.tariff().pricePerKg() * kg)
                : "-");
        value.addClassName("dc-sample-price");
        Div box = new Div(label, value);
        box.addClassName("dc-sample");
        return box;
    }

    private Div fact(VaadinIcon iconType, String text) {
        Icon icon = iconType.create();
        icon.getElement().setAttribute("aria-hidden", "true");
        Span label = new Span(text);
        Div fact = new Div(icon, label);
        fact.addClassName("dc-service-fact");
        return fact;
    }

    // ------------------------------------------------------------------
    // Dialog tambah / ubah (admin)
    // ------------------------------------------------------------------

    private void openForm(ShippingService existing) {
        boolean editing = existing != null;

        TextField courier = field("Nama kurir", "Contoh: JNE");
        TextField serviceName = field("Nama layanan", "Contoh: REG");
        TextField baseFee = field("Tarif dasar (Rp)", "Contoh: 2000");
        TextField pricePerKg = field("Tarif per kg (Rp)", "Contoh: 10000");
        TextField maxWeight = field("Batas berat (kg)", "Contoh: 30");
        TextField estimatedDays = field("Estimasi tiba (hari)", "Contoh: 3");

        if (editing) {
            courier.setValue(existing.courier());
            serviceName.setValue(existing.serviceName());
            baseFee.setValue(String.valueOf(existing.tariff().baseFee()));
            pricePerKg.setValue(String.valueOf(existing.tariff().pricePerKg()));
            maxWeight.setValue(String.valueOf(existing.tariff().maxWeightKg()));
            estimatedDays.setValue(String.valueOf(existing.tariff().estimatedDays()));
        }

        AtomicReference<String> pendingName = new AtomicReference<>();
        AtomicReference<byte[]> pendingData = new AtomicReference<>();
        Upload upload = UiKit.imageUpload(pendingName, pendingData);
        Span uploadLabel = new Span(editing ? "Ganti logo kurir (opsional)" : "Logo kurir (opsional)");
        uploadLabel.getStyle().set("font-weight", "600").set("font-size", "0.9rem");
        Div uploadBox = new Div(uploadLabel, upload);
        uploadBox.addClassName("full");

        Div form = new Div(courier, serviceName, baseFee, pricePerKg, maxWeight, estimatedDays, uploadBox);
        form.addClassName("dc-form-grid");

        Dialog dialog = new Dialog();
        ProgressBar loadingBar = new ProgressBar();
        Button cancel = new Button("Batal", VaadinIcon.CLOSE.create(), event -> dialog.close());
        Button save = new Button("Simpan", VaadinIcon.CHECK.create());
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        save.addClickListener(event -> {
            loadingBar.setVisible(true);
            save.setEnabled(false);
            try {
                ServiceForm data = new ServiceForm(courier.getValue(), serviceName.getValue(), baseFee.getValue(),
                        pricePerKg.getValue(), maxWeight.getValue(), estimatedDays.getValue());
                String imagePath = storeLogoIfAny(pendingName.get(), pendingData.get());
                if (editing) {
                    serviceUseCase.update(existing.id(), data, imagePath);
                    UiKit.success("Layanan berhasil diperbarui");
                } else {
                    serviceUseCase.add(data, imagePath);
                    UiKit.success("Layanan berhasil ditambahkan");
                }
                dialog.close();
                refresh();
            } catch (DomainException | IOException ex) {
                loadingBar.setVisible(false);
                save.setEnabled(true);
                UiKit.error(ex.getMessage());
            }
        });

        UiKit.buildDialog(dialog, editing ? "Ubah Layanan" : "Tambah Layanan", "560px", loadingBar, form, cancel, save);
        dialog.open();
    }

    private TextField field(String label, String placeholder) {
        TextField field = new TextField(label);
        field.setPlaceholder(placeholder);
        field.setWidthFull();
        return field;
    }

    private String storeLogoIfAny(String filename, byte[] data) throws IOException {
        if (filename == null || filename.isBlank() || data == null) {
            return null;
        }
        return fileStorage.store("services", filename, new ByteArrayInputStream(data));
    }

    // ------------------------------------------------------------------
    // Dialog hapus (admin)
    // ------------------------------------------------------------------

    private void openDeleteDialog(ShippingService service) {
        Dialog dialog = new Dialog();
        ProgressBar loadingBar = new ProgressBar();
        Paragraph message = new Paragraph("Hapus layanan " + service.label()
                + "? Layanan yang masih dipakai estimasi tidak dapat dihapus.");
        message.getStyle().set("margin", "0");

        Button cancel = new Button("Batal", VaadinIcon.CLOSE.create(), event -> dialog.close());
        Button confirm = new Button("Hapus", VaadinIcon.TRASH.create());
        confirm.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        confirm.addClickListener(event -> {
            loadingBar.setVisible(true);
            confirm.setEnabled(false);
            try {
                serviceUseCase.remove(service.id());
                UiKit.success("Layanan berhasil dihapus");
                dialog.close();
                refresh();
            } catch (DomainException ex) {
                loadingBar.setVisible(false);
                confirm.setEnabled(true);
                UiKit.error(ex.getMessage());
            }
        });

        UiKit.buildDialog(dialog, "Hapus Layanan", "460px", loadingBar, message, cancel, confirm);
        dialog.open();
    }
}
