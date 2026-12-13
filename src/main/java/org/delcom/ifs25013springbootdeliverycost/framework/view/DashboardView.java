package org.delcom.ifs25013springbootdeliverycost.framework.view;

import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentEventListener;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.AfterNavigationEvent;
import com.vaadin.flow.router.AfterNavigationObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25013springbootdeliverycost.adapter.presenter.EstimateCsvExporter;
import org.delcom.ifs25013springbootdeliverycost.adapter.presenter.ShippingPresenter;
import org.delcom.ifs25013springbootdeliverycost.adapter.storage.FileStorage;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.CostBreakdown;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Parcel;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ServiceSort;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Shipment;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShipmentEstimate;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShipmentSort;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShippingService;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.User;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.DomainException;
import org.delcom.ifs25013springbootdeliverycost.framework.auth.AuthSession;
import org.delcom.ifs25013springbootdeliverycost.usecase.ShipmentRequest;
import org.delcom.ifs25013springbootdeliverycost.usecase.ShipmentUseCase;
import org.delcom.ifs25013springbootdeliverycost.usecase.ShippingAiUseCase;
import org.delcom.ifs25013springbootdeliverycost.usecase.ShippingServiceUseCase;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

/**
 * Halaman utama: ringkasan estimasi, kalkulator biaya, perbandingan kurir, wawasan penghematan,
 * dan rekomendasi AI.
 */
@Route(value = "", layout = MainLayout.class)
@PageTitle("Estimasi Saya - DeliveryCost")
public class DashboardView extends Div implements AfterNavigationObserver {

    private static final String ALL_COURIERS = "Semua kurir";
    private static final String EXAMPLE_CHEAP =
            "Kirim buku 4 kg dari Balige ke Medan, pilih yang paling murah.";
    private static final String EXAMPLE_FAST =
            "Kirim laptop 2,5 kg dari Balige ke Jakarta, harus sampai secepatnya.";
    private static final String EXAMPLE_BOTH =
            "Kirim laptop 2,5 kg dari Balige ke Jakarta, harus sampai secepatnya. "
                    + "Dan kirim buku 4 kg dari Balige ke Medan, pilih yang paling murah.";

    /** Isian awal dialog kalkulator (kosong, dari estimasi lama, dari cek cepat, atau dari satu layanan). */
    private record Prefill(
            int serviceId,
            String origin,
            String destination,
            String weight,
            String declaredValue,
            String length,
            String width,
            String height,
            String extraFee,
            boolean insured,
            String note,
            boolean autoCompare
    ) {
        static Prefill empty() {
            return new Prefill(0, "", "", "", "", "", "", "", "", false, "", false);
        }

        static Prefill quick(String origin, String destination, String weight) {
            return new Prefill(0, origin, destination, weight, "", "", "", "", "", false, "", true);
        }

        static Prefill forService(ShippingService service) {
            return new Prefill(service.id(), "", "", "", "", "", "", "", "", false, "", false);
        }

        static Prefill fromEstimate(ShipmentEstimate estimate) {
            Shipment shipment = estimate.shipment();
            Parcel parcel = shipment.parcel();
            return new Prefill(
                    shipment.service().serviceId(),
                    shipment.route().origin(),
                    shipment.route().destination(),
                    BigDecimal.valueOf(parcel.weightKg()).stripTrailingZeros().toPlainString(),
                    zeroAsBlank(parcel.declaredValue()),
                    zeroAsBlank(parcel.lengthCm()),
                    zeroAsBlank(parcel.widthCm()),
                    zeroAsBlank(parcel.heightCm()),
                    zeroAsBlank(shipment.cost().extraFee()),
                    shipment.insured(),
                    shipment.note() == null ? "" : shipment.note(),
                    false);
        }
    }

    private final ShipmentUseCase shipmentUseCase;
    private final ShippingServiceUseCase serviceUseCase;
    private final ShippingAiUseCase aiUseCase;
    private final ShippingPresenter presenter;
    private final EstimateCsvExporter csvExporter;
    private final FileStorage fileStorage;

    private final Grid<ShipmentEstimate> grid = new Grid<>(ShipmentEstimate.class, false);
    private final TextField searchField = new TextField();
    private final Select<String> courierFilter = new Select<>();
    private final Select<ShipmentSort> sortSelect = new Select<>();
    private final Paragraph statusLabel = new Paragraph();
    private final Div emptyHolder = new Div();
    private final Span statCount = new Span("0");
    private final Span statTotal = new Span("Rp 0");
    private final Span statAverage = new Span("Rp 0");
    private final Span statLowest = new Span("Rp 0");
    private final Div courierBars = new Div();
    private final Span savingValue = new Span("Rp 0");
    private final Paragraph savingText = new Paragraph();
    private final Div savingMeta = new Div();
    private final TextField quickOrigin = new TextField("Kota asal");
    private final TextField quickDestination = new TextField("Kota tujuan");
    private final TextField quickWeight = new TextField("Berat (kg)");
    private final Map<Integer, ShippingService> serviceById = new HashMap<>();
    private final Map<Integer, ShipmentUseCase.Quote> alternatives = new HashMap<>();
    private List<ShippingService> catalog = new ArrayList<>();
    private List<ShipmentEstimate> currentResults = new ArrayList<>();

    public DashboardView(
            ShipmentUseCase shipmentUseCase,
            ShippingServiceUseCase serviceUseCase,
            ShippingAiUseCase aiUseCase,
            ShippingPresenter presenter,
            EstimateCsvExporter csvExporter,
            FileStorage fileStorage
    ) {
        this.shipmentUseCase = shipmentUseCase;
        this.serviceUseCase = serviceUseCase;
        this.aiUseCase = aiUseCase;
        this.presenter = presenter;
        this.csvExporter = csvExporter;
        this.fileStorage = fileStorage;

        addClassName("dc-page");
        configureGrid();
        configureToolbar();
        add(buildHero(), buildStats(), buildInsights(), buildListCard());
        refreshAll();
    }

    private User requireUser() {
        return AuthSession.currentUser().orElseThrow();
    }

    /** Dibuka dari Katalog Layanan lewat {@code /?service=ID}: kalkulator langsung terisi layanan itu. */
    @Override
    public void afterNavigation(AfterNavigationEvent event) {
        List<String> values = event.getLocation().getQueryParameters().getParameters()
                .getOrDefault("service", List.of());
        if (values.isEmpty()) {
            return;
        }
        try {
            int id = Integer.parseInt(values.get(0));
            ShippingService service = serviceById.get(id);
            if (service != null) {
                openCalculator(null, Prefill.forService(service));
            }
        } catch (NumberFormatException ex) {
            UiKit.error("Layanan yang dipilih tidak valid");
        }
    }

    // ------------------------------------------------------------------
    // Hero, cek ongkir cepat, kartu ringkasan
    // ------------------------------------------------------------------

    private Div buildHero() {
        Span eyebrow = new Span(UiKit.icon("truck"), new Span("Kalkulator Biaya Pengiriman"));
        eyebrow.addClassName("dc-eyebrow");

        H1 title = new H1("Hitung ongkir, bandingkan kurir, pilih yang paling hemat");
        Paragraph description = new Paragraph(
                "Masukkan berat, ukuran, dan nilai barangmu. DeliveryCost menghitung biaya tiap kurir "
                        + "lengkap dengan asuransi dan perkiraan tanggal tiba, lalu kamu tinggal memilih yang paling pas.");

        Button calcButton = new Button("Hitung Biaya Baru", VaadinIcon.CALC.create(),
                event -> openCalculator(null, Prefill.empty()));
        calcButton.addClassName("dc-btn-accent");
        Button aiButton = new Button("Rekomendasi AI", VaadinIcon.MAGIC.create(), event -> openAiDialog());
        aiButton.addClassName("dc-btn-ghost");
        Div actions = new Div(calcButton, aiButton);
        actions.addClassName("dc-hero-actions");

        Div text = new Div(eyebrow, title, description, actions);
        text.addClassName("dc-hero-text");

        Div hero = new Div(text, buildQuickCheck());
        hero.addClassName("dc-hero");
        return hero;
    }

    private Div buildQuickCheck() {
        H2 title = new H2();
        title.add(UiKit.icon("flash"), new Span("Cek Ongkir Cepat"));
        title.addClassName("dc-quick-title");
        Paragraph hint = new Paragraph("Isi tiga data ini, lalu bandingkan semua kurir sekaligus.");
        hint.addClassName("dc-hint");

        quickOrigin.setPlaceholder("Contoh: Balige");
        quickDestination.setPlaceholder("Contoh: Jakarta");
        quickWeight.setPlaceholder("Contoh: 2,5");
        for (TextField field : List.of(quickOrigin, quickDestination, quickWeight)) {
            field.setWidthFull();
        }
        quickWeight.addClassName("full");
        quickWeight.addKeyPressListener(Key.ENTER, event -> startQuickCheck());

        Div fields = new Div(quickOrigin, quickDestination, quickWeight);
        fields.addClassName("dc-quick-grid");

        Button compare = new Button("Bandingkan Semua Kurir", VaadinIcon.TRUCK.create(),
                event -> startQuickCheck());
        compare.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        compare.setWidthFull();
        compare.getStyle().set("margin-top", "0.5rem");

        Div card = new Div(title, hint, fields, compare);
        card.addClassName("dc-quick");
        return card;
    }

    private void startQuickCheck() {
        String origin = quickOrigin.getValue() == null ? "" : quickOrigin.getValue().trim();
        String destination = quickDestination.getValue() == null ? "" : quickDestination.getValue().trim();
        String weight = quickWeight.getValue() == null ? "" : quickWeight.getValue().trim();
        if (origin.isEmpty() || destination.isEmpty() || weight.isEmpty()) {
            UiKit.error("Isi kota asal, kota tujuan, dan berat terlebih dahulu");
            return;
        }
        openCalculator(null, Prefill.quick(origin, destination, weight));
    }

    private Div buildStats() {
        Div stats = new Div(
                UiKit.statCard("Jumlah Estimasi", statCount, "tersimpan di akunmu",
                        VaadinIcon.CUBES.create(), "blue"),
                UiKit.statCard("Total Biaya", statTotal, "akumulasi semua kiriman",
                        VaadinIcon.COIN_PILES.create(), "navy"),
                UiKit.statCard("Rata-rata per Kiriman", statAverage, "dari seluruh estimasi",
                        VaadinIcon.SCALE.create(), "orange"),
                UiKit.statCard("Biaya Termurah", statLowest, "kiriman paling hemat",
                        VaadinIcon.TRUCK.create(), "green")
        );
        stats.addClassName("dc-stats");
        return stats;
    }

    private void updateSummary() {
        ShipmentUseCase.Summary summary = shipmentUseCase.summary(requireUser().getId());
        statCount.setText(String.valueOf(summary.count()));
        statTotal.setText(presenter.formatMoney(summary.totalCost()));
        statAverage.setText(presenter.formatMoney(summary.averageCost()));
        statLowest.setText(presenter.formatMoney(summary.lowestCost()));
        updateInsights(summary.count());
    }

    // ------------------------------------------------------------------
    // Wawasan: biaya per kurir dan peluang hemat
    // ------------------------------------------------------------------

    private Div buildInsights() {
        H2 barsTitle = new H2("Biaya per Kurir");
        barsTitle.addClassName("dc-card-title");
        Paragraph barsSub = new Paragraph("Ke kurir mana uang pengirimanmu paling banyak terpakai.");
        barsSub.addClassName("dc-card-sub");
        courierBars.addClassName("dc-bars");
        Div barsCard = new Div(new Div(barsTitle, barsSub), courierBars);
        barsCard.addClassName("dc-card");

        H2 savingTitle = new H2("Peluang Hemat");
        savingTitle.addClassName("dc-card-title");
        savingValue.addClassName("dc-saving-value");
        savingText.addClassName("dc-saving-text");
        savingMeta.addClassName("dc-saving-meta");
        Div savingCard = new Div(savingTitle, savingValue, savingText, savingMeta);
        savingCard.addClassNames("dc-card", "dc-saving");

        Div insights = new Div(barsCard, savingCard);
        insights.addClassName("dc-insights");
        return insights;
    }

    private void updateInsights(int estimateCount) {
        int userId = requireUser().getId();

        courierBars.removeAll();
        List<ShipmentUseCase.CourierShare> shares = shipmentUseCase.courierBreakdown(userId);
        if (shares.isEmpty()) {
            Paragraph none = new Paragraph("Grafik muncul setelah kamu menyimpan estimasi pertama.");
            none.addClassName("dc-hint");
            courierBars.add(none);
        } else {
            long max = shares.get(0).totalCost();
            for (ShipmentUseCase.CourierShare share : shares) {
                int percent = max == 0 ? 0 : (int) Math.round(share.totalCost() * 100.0 / max);
                courierBars.add(UiKit.courierBar(
                        share.courier(),
                        presenter.initials(share.courier()),
                        share.count() + " estimasi",
                        percent,
                        presenter.formatMoney(share.totalCost())));
            }
        }

        ShipmentUseCase.Insights insights = shipmentUseCase.insights(userId);
        savingMeta.removeAll();
        savingValue.setText(presenter.formatMoney(insights.potentialSavings()));
        if (estimateCount == 0) {
            savingText.setText("Simpan estimasi pertamamu. DeliveryCost akan menunjukkan di mana kamu bisa menghemat.");
            return;
        }
        if (insights.improvableCount() == 0) {
            savingText.setText("Semua estimasimu sudah memakai layanan termurah untuk paketnya. Mantap!");
        } else {
            savingText.setText(insights.improvableCount() + " dari " + estimateCount
                    + " estimasimu bisa lebih murah bila memakai layanan termurah untuk paket yang sama.");
            savingMeta.add(UiKit.iconBadge(UiKit.icon("piggy-bank"),
                    insights.improvableCount() + " estimasi bisa dihemat", "green"));
        }
        savingMeta.add(UiKit.iconBadge(UiKit.icon("star"),
                "Kurir favorit: " + insights.topCourier() + " (" + insights.topCourierCount() + "x)", "blue"));
    }

    // ------------------------------------------------------------------
    // Daftar estimasi
    // ------------------------------------------------------------------

    private Div buildListCard() {
        H2 title = new H2("Daftar Estimasi");
        title.addClassName("dc-card-title");

        Button export = new Button("Ekspor CSV", UiKit.icon("download"), event -> exportCsv());
        export.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        Div head = new Div(title, export);
        head.addClassName("dc-card-head");

        statusLabel.addClassName("dc-muted");

        Div card = new Div(head, buildToolbar(), statusLabel, emptyHolder, grid);
        card.addClassName("dc-card");
        card.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "0.7rem");
        return card;
    }

    private void exportCsv() {
        if (currentResults.isEmpty()) {
            UiKit.error("Belum ada estimasi untuk diekspor");
            return;
        }
        String filename = "deliverycost-estimasi-" + LocalDate.now() + ".csv";
        UiKit.downloadText(filename, "﻿" + csvExporter.export(currentResults), "text/csv;charset=utf-8");
        UiKit.success("Mengunduh " + currentResults.size() + " estimasi (" + filename + ")");
    }

    private void configureGrid() {
        grid.addComponentColumn(this::createPhoto).setHeader("Foto").setAutoWidth(true).setFlexGrow(0);
        grid.addComponentColumn(estimate -> {
            ShippingService service = serviceById.get(estimate.shipment().service().serviceId());
            String imagePath = service == null ? null : service.imagePath();
            return UiKit.courierBadge(
                    estimate.shipment().service().courier(),
                    estimate.shipment().service().serviceName(),
                    imagePath,
                    presenter.initials(estimate.shipment().service().courier()));
        }).setHeader("Layanan").setAutoWidth(true).setFlexGrow(1);
        grid.addComponentColumn(estimate -> UiKit.routeLine(
                        estimate.shipment().route().origin(), estimate.shipment().route().destination()))
                .setHeader("Rute").setAutoWidth(true).setFlexGrow(1);
        grid.addColumn(estimate -> presenter.formatKg(estimate.shipment().cost().chargeableKg()))
                .setHeader("Berat Tagih").setAutoWidth(true).setFlexGrow(0);
        grid.addComponentColumn(this::createCostCell).setHeader("Total Biaya").setAutoWidth(true).setFlexGrow(0);
        grid.addComponentColumn(this::createEtaCell).setHeader("Tiba").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(presenter::formatCreatedAt).setHeader("Dibuat").setAutoWidth(true).setFlexGrow(0);
        grid.addComponentColumn(this::createActions).setHeader("Aksi").setAutoWidth(true).setFlexGrow(0);
        grid.addItemDoubleClickListener(event -> openDetail(event.getItem()));
        grid.setWidthFull();
        grid.setMinHeight("260px");
        grid.setHeight("min(68vh, 640px)");
        GridStyles.apply(grid);
    }

    private Component createPhoto(ShipmentEstimate estimate) {
        if (estimate.photoPath() == null || estimate.photoPath().isBlank()) {
            Span none = new Span("-");
            none.addClassName("dc-muted");
            return none;
        }
        return ImagePreviewDialog.clickableThumbnail(
                "/uploads/" + estimate.photoPath(),
                "Foto barang kiriman ke " + estimate.shipment().route().destination(),
                "44px");
    }

    /** Total biaya + lencana asuransi + lencana potensi hemat (bila ada layanan yang lebih murah). */
    private Div createCostCell(ShipmentEstimate estimate) {
        Span money = new Span(presenter.formatMoney(estimate.totalCost()));
        money.addClassName("dc-money");
        Div badges = new Div();
        badges.addClassName("dc-badge-row");
        if (estimate.shipment().insured()) {
            badges.add(UiKit.iconBadge(UiKit.icon("shield"), "Asuransi", "green"));
        }
        ShipmentUseCase.Quote alternative = alternatives.get(estimate.id());
        if (alternative != null) {
            Span saving = UiKit.iconBadge(UiKit.icon("piggy-bank"),
                    "Hemat " + presenter.formatMoney(estimate.totalCost() - alternative.cost().total()), "orange");
            saving.getElement().setAttribute("title",
                    "Dengan " + alternative.service().label() + " biayanya " + presenter.formatMoney(alternative.cost().total()));
            badges.add(saving);
        }
        Div cell = new Div(money, badges);
        cell.addClassName("dc-cell-stack");
        return cell;
    }

    private Div createEtaCell(ShipmentEstimate estimate) {
        ShippingService service = serviceById.get(estimate.shipment().service().serviceId());
        Div cell = new Div();
        if (service == null) {
            cell.add(new Span("-"));
            return cell;
        }
        int days = service.tariff().estimatedDays();
        Span primary = new Span(presenter.formatDays(days));
        primary.addClassName("dc-eta");
        Span secondary = new Span(presenter.formatArrival(estimate.createdAt().toLocalDate(), days));
        secondary.addClassName("dc-eta-sub");
        cell.add(primary, secondary);
        return cell;
    }

    private Div createActions(ShipmentEstimate estimate) {
        Button detail = iconButton(VaadinIcon.EYE.create(), "Lihat rincian", event -> openDetail(estimate));
        Button edit = iconButton(VaadinIcon.EDIT.create(), "Ubah estimasi",
                event -> openCalculator(estimate, Prefill.fromEstimate(estimate)));
        Button duplicate = iconButton(UiKit.icon("copy"), "Duplikat jadi estimasi baru",
                event -> openCalculator(null, Prefill.fromEstimate(estimate)));
        Button delete = iconButton(VaadinIcon.TRASH.create(), "Hapus estimasi", event -> openDeleteDialog(estimate));
        delete.addThemeVariants(ButtonVariant.LUMO_ERROR);
        Div actions = new Div(detail, edit, duplicate, delete);
        actions.addClassName("dc-row-actions");
        return actions;
    }

    private static Button iconButton(
            Component buttonIcon,
            String label,
            ComponentEventListener<ClickEvent<Button>> listener
    ) {
        Button button = new Button(buttonIcon, listener);
        button.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ICON);
        button.getElement().setAttribute("aria-label", label);
        button.getElement().setAttribute("title", label);
        return button;
    }

    private void configureToolbar() {
        searchField.setPlaceholder("Cari rute, kurir, atau catatan...");
        searchField.getElement().setAttribute("aria-label", "Cari estimasi pengiriman");
        searchField.setPrefixComponent(VaadinIcon.SEARCH.create());
        searchField.setClearButtonVisible(true);
        searchField.setWidthFull();
        searchField.addKeyPressListener(Key.ENTER, event -> applyFilters());
        searchField.addValueChangeListener(event -> {
            if (event.isFromClient() && (event.getValue() == null || event.getValue().isBlank())) {
                applyFilters();
            }
        });

        courierFilter.setWidth("12rem");
        courierFilter.setAriaLabel("Filter kurir");
        courierFilter.addValueChangeListener(event -> {
            if (event.isFromClient()) {
                applyFilters();
            }
        });

        sortSelect.setItems(ShipmentSort.values());
        sortSelect.setItemLabelGenerator(ShipmentSort::label);
        sortSelect.setValue(ShipmentSort.NEWEST_FIRST);
        sortSelect.setWidth("13rem");
        sortSelect.setAriaLabel("Urutan estimasi");
        sortSelect.addValueChangeListener(event -> {
            if (event.isFromClient()) {
                applyFilters();
            }
        });
    }

    private Div buildToolbar() {
        Div searchBox = new Div(searchField);
        searchBox.addClassName("grow");

        Button searchButton = new Button("Cari", VaadinIcon.SEARCH.create(), event -> applyFilters());
        Button refreshButton = new Button("Muat Ulang", VaadinIcon.REFRESH.create(), event -> refreshAll());
        Button newButton = new Button("Estimasi Baru", VaadinIcon.PLUS.create(),
                event -> openCalculator(null, Prefill.empty()));
        newButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Div toolbar = new Div(searchBox, courierFilter, sortSelect, searchButton, refreshButton, newButton);
        toolbar.addClassName("dc-toolbar");
        return toolbar;
    }

    // ------------------------------------------------------------------
    // Muat data
    // ------------------------------------------------------------------

    private void reloadServices() {
        serviceById.clear();
        catalog = serviceUseCase.list("", ServiceSort.NAME_ASC);
        for (ShippingService service : catalog) {
            serviceById.put(service.id(), service);
        }
        List<String> couriers = new ArrayList<>();
        couriers.add(ALL_COURIERS);
        couriers.addAll(serviceUseCase.listCouriers());
        courierFilter.setItems(couriers);
    }

    private void refreshAll() {
        reloadServices();
        searchField.clear();
        courierFilter.setValue(ALL_COURIERS);
        sortSelect.setValue(ShipmentSort.NEWEST_FIRST);
        applyFilters();
    }

    private void applyFilters() {
        String keyword = searchField.getValue() == null ? "" : searchField.getValue().trim();
        String courier = courierFilter.getValue() == null || ALL_COURIERS.equals(courierFilter.getValue())
                ? ""
                : courierFilter.getValue();
        ShipmentSort sort = sortSelect.getValue() == null ? ShipmentSort.NEWEST_FIRST : sortSelect.getValue();

        List<ShipmentEstimate> results = shipmentUseCase.list(requireUser().getId(), keyword, courier, sort);
        currentResults = results;
        alternatives.clear();
        for (ShipmentEstimate item : results) {
            shipmentUseCase.cheaperAlternative(item, catalog)
                    .ifPresent(quote -> alternatives.put(item.id(), quote));
        }
        grid.setItems(results);
        updateSummary();

        boolean filtering = !keyword.isBlank() || !courier.isBlank();
        boolean empty = results.isEmpty();
        grid.setVisible(!empty);
        emptyHolder.removeAll();
        if (empty) {
            emptyHolder.add(filtering ? buildNoMatchState() : buildFirstTimeState());
        }
        statusLabel.setText(results.size() + " estimasi · urutan: " + sort.label());
    }

    private Div buildFirstTimeState() {
        Button calc = new Button("Hitung Biaya Baru", VaadinIcon.CALC.create(),
                event -> openCalculator(null, Prefill.empty()));
        calc.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button ai = new Button("Rekomendasi AI", VaadinIcon.MAGIC.create(), event -> openAiDialog());
        return UiKit.emptyState(UiKit.icon("cube"), "Belum ada estimasi",
                "Hitung biaya kiriman pertamamu, atau ceritakan kebutuhanmu dan biarkan AI memilihkan layanan yang paling cocok.",
                calc, ai);
    }

    private Div buildNoMatchState() {
        Button reset = new Button("Hapus Filter", VaadinIcon.REFRESH.create(), event -> refreshAll());
        reset.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        return UiKit.emptyState(UiKit.icon("search"), "Tidak ada yang cocok",
                "Tidak ada estimasi yang cocok dengan pencarian atau filter kurirmu. Coba kata kunci lain.", reset);
    }

    // ------------------------------------------------------------------
    // Dialog rincian
    // ------------------------------------------------------------------

    private void openDetail(ShipmentEstimate estimate) {
        Shipment shipment = estimate.shipment();
        CostBreakdown cost = shipment.cost();
        Parcel parcel = shipment.parcel();
        ShippingService service = serviceById.get(shipment.service().serviceId());
        int days = service == null ? 0 : service.tariff().estimatedDays();
        LocalDate created = estimate.createdAt().toLocalDate();

        Div head = new Div(UiKit.courierBadge(shipment.service().courier(), shipment.service().serviceName(),
                service == null ? null : service.imagePath(), presenter.initials(shipment.service().courier())));
        head.addClassName("dc-detail-head");
        Div headBadges = new Div();
        headBadges.addClassName("dc-badge-row");
        headBadges.getStyle().set("display", "flex").set("gap", "0.3rem");
        headBadges.add(shipment.insured()
                ? UiKit.iconBadge(UiKit.icon("shield"), "Diasuransikan", "green")
                : UiKit.badge("Tanpa asuransi", "gray"));
        head.add(headBadges);

        Div timeline = buildTimeline(shipment, created, days);

        int maxKg = Math.max(1, Math.max(parcel.actualKg(), Math.max(parcel.volumetricKg(), cost.chargeableKg())));
        Div weights = new Div(
                UiKit.weightRow("Berat aktual", presenter.formatKg(parcel.actualKg()),
                        parcel.actualKg() * 100 / maxKg, false),
                UiKit.weightRow("Volumetrik", presenter.formatKg(parcel.volumetricKg()),
                        parcel.volumetricKg() * 100 / maxKg, false),
                UiKit.weightRow("Berat tagih", presenter.formatKg(cost.chargeableKg()),
                        cost.chargeableKg() * 100 / maxKg, true));
        weights.addClassName("dc-weights");

        Div rows = new Div(
                UiKit.row("Tarif dasar", presenter.formatMoney(cost.baseFee()), false),
                UiKit.row("Biaya berat (" + presenter.formatKg(cost.chargeableKg()) + ")",
                        presenter.formatMoney(cost.weightFee()), false),
                UiKit.row("Asuransi", presenter.formatMoney(cost.insuranceFee()), false),
                UiKit.row("Biaya tambahan", presenter.formatMoney(cost.extraFee()), false)
        );

        Div body = new Div(head, timeline,
                UiKit.totalCard("Total biaya", presenter.formatMoney(cost.total()),
                        presenter.formatKg(cost.chargeableKg()) + (days > 0 ? " · " + presenter.formatDays(days) : "")),
                weights, rows);

        shipmentUseCase.cheaperAlternative(estimate, catalog).ifPresent(alternative -> {
            Paragraph tip = new Paragraph("Tips hemat: dengan " + alternative.service().label()
                    + " biayanya " + presenter.formatMoney(alternative.cost().total()) + ", lebih murah "
                    + presenter.formatMoney(estimate.totalCost() - alternative.cost().total()) + ".");
            tip.addClassName("dc-hint");
            tip.getStyle().set("margin-top", "0.75rem").set("font-weight", "600");
            body.add(tip);
        });

        String note = shipment.note();
        if (note != null && !note.isBlank()) {
            Paragraph noteText = new Paragraph("Catatan: " + note);
            noteText.addClassName("dc-hint");
            noteText.getStyle().set("margin-top", "0.6rem");
            body.add(noteText);
        }

        Dialog dialog = new Dialog();
        Button copy = new Button("Salin Ringkasan", UiKit.icon("copy"), event -> {
            UiKit.copyToClipboard(presenter.formatShareText(estimate, days));
            UiKit.success("Ringkasan estimasi disalin");
        });
        Button close = new Button("Tutup", VaadinIcon.CLOSE.create(), event -> dialog.close());
        close.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        UiKit.buildDialog(dialog, UiKit.icon("clipboard"), "Rincian Biaya Pengiriman", "560px",
                new ProgressBar(), body, copy, close);
        dialog.open();
    }

    private Div buildTimeline(Shipment shipment, LocalDate created, int days) {
        Div start = timelineNode(shipment.route().origin(), "Dibuat " + presenter.formatDate(created), false);
        Div end = timelineNode(shipment.route().destination(),
                days > 0 ? "Tiba " + presenter.formatArrival(created, days) : "Perkiraan tiba tidak tersedia", true);

        Div line = new Div();
        line.addClassName("dc-timeline-line");
        Span daysChip = new Span(UiKit.icon("clock"), new Span(days > 0 ? presenter.formatDays(days) : "-"));
        daysChip.addClassName("dc-timeline-days");
        Div mid = new Div(line, daysChip);
        mid.addClassName("dc-timeline-mid");

        Div timeline = new Div(start, mid, end);
        timeline.addClassName("dc-timeline");
        return timeline;
    }

    private static Div timelineNode(String place, String date, boolean end) {
        Span placeText = new Span(place);
        placeText.addClassName("dc-timeline-place");
        Span dateText = new Span(date);
        dateText.addClassName("dc-timeline-date");
        Div node = new Div(placeText, dateText);
        node.addClassName("dc-timeline-node");
        if (end) {
            node.addClassName("dc-timeline-node--end");
        }
        return node;
    }

    // ------------------------------------------------------------------
    // Dialog hapus
    // ------------------------------------------------------------------

    private void openDeleteDialog(ShipmentEstimate estimate) {
        Dialog dialog = new Dialog();
        ProgressBar loadingBar = new ProgressBar();

        Paragraph message = new Paragraph("Hapus estimasi "
                + estimate.shipment().service().label() + " untuk rute "
                + presenter.formatRoute(estimate) + " sebesar "
                + presenter.formatMoney(estimate.totalCost()) + "? Tindakan ini tidak dapat dibatalkan.");
        message.getStyle().set("margin", "0");

        Button cancel = new Button("Batal", VaadinIcon.CLOSE.create(), event -> dialog.close());
        Button confirm = new Button("Hapus", VaadinIcon.TRASH.create());
        confirm.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        confirm.addClickListener(event -> {
            loadingBar.setVisible(true);
            confirm.setEnabled(false);
            try {
                shipmentUseCase.remove(requireUser().getId(), estimate.id());
                UiKit.success("Estimasi berhasil dihapus");
                dialog.close();
                refreshAll();
            } catch (DomainException ex) {
                loadingBar.setVisible(false);
                confirm.setEnabled(true);
                UiKit.error(ex.getMessage());
            }
        });

        UiKit.buildDialog(dialog, UiKit.icon("trash"), "Hapus Estimasi", "460px", loadingBar, message, cancel, confirm);
        dialog.open();
    }

    // ------------------------------------------------------------------
    // Dialog kalkulator (tambah / ubah / duplikat / cek cepat)
    // ------------------------------------------------------------------

    private void openCalculator(ShipmentEstimate existing, Prefill prefill) {
        List<ShippingService> services = serviceUseCase.list("", ServiceSort.NAME_ASC);
        if (services.isEmpty()) {
            UiKit.error("Katalog layanan masih kosong, minta admin menambahkan layanan");
            return;
        }
        boolean editing = existing != null;

        Select<ShippingService> serviceSelect = new Select<>();
        serviceSelect.setLabel("Kurir dan layanan");
        serviceSelect.setItems(services);
        serviceSelect.setItemLabelGenerator(service -> service.label() + " (" + presenter.formatPricePerKg(service) + ")");
        serviceSelect.setWidthFull();
        serviceSelect.setValue(services.stream().filter(s -> s.id() == prefill.serviceId())
                .findFirst().orElse(services.get(0)));

        TextField origin = field("Kota asal", "Contoh: Balige", prefill.origin());
        TextField destination = field("Kota tujuan", "Contoh: Jakarta", prefill.destination());
        TextField weight = field("Berat (kg)", "Contoh: 2,5", prefill.weight());
        TextField declaredValue = field("Nilai barang (Rp)", "Wajib bila diasuransikan", prefill.declaredValue());
        TextField length = field("Panjang (cm)", "Opsional", prefill.length());
        TextField width = field("Lebar (cm)", "Opsional", prefill.width());
        TextField height = field("Tinggi (cm)", "Opsional", prefill.height());
        TextField extraFee = field("Biaya tambahan (Rp)", "Opsional, mis. packing kayu", prefill.extraFee());
        Checkbox insured = new Checkbox("Asuransikan paket (0,2% dari nilai barang, minimal Rp 1.000)");
        insured.setValue(prefill.insured());
        TextArea note = new TextArea("Catatan");
        note.setPlaceholder("Opsional");
        note.setWidthFull();
        note.setMaxLength(200);
        note.setValue(prefill.note());

        Span dimensionHint = new Span("Isi ukuran kemasan bila ada. Berat volumetrik = p x l x t / 6000, "
                + "dan yang ditagih adalah yang terbesar antara berat aktual dan volumetrik.");
        dimensionHint.addClassNames("dc-hint", "full");

        AtomicReference<String> pendingPhotoName = new AtomicReference<>();
        AtomicReference<byte[]> pendingPhotoData = new AtomicReference<>();
        Upload upload = UiKit.imageUpload(pendingPhotoName, pendingPhotoData);
        Span uploadLabel = new Span(editing ? "Ganti foto barang (opsional)" : "Foto barang (opsional)");
        uploadLabel.getStyle().set("font-weight", "600").set("font-size", "0.9rem");
        Div uploadBox = new Div(uploadLabel, upload);
        uploadBox.addClassName("full");

        Div form = new Div(
                formSection("Rute dan berat", "map-marker"), origin, destination, weight, declaredValue,
                formSection("Ukuran kemasan", "cube"), dimensionHint, length, width, height, extraFee,
                formSection("Layanan dan asuransi", "truck"), serviceSelect, insured, note, uploadBox);
        form.addClassName("dc-form-grid");
        serviceSelect.addClassName("full");
        insured.addClassName("full");
        note.addClassName("full");

        Div result = new Div();
        result.addClassName("dc-result");
        showResultHint(result, null);

        Div layout = new Div(form, result);
        layout.addClassName("dc-calc-layout");

        Supplier<ShipmentRequest> requestSupplier = () -> new ShipmentRequest(
                origin.getValue(), destination.getValue(), weight.getValue(),
                length.getValue(), width.getValue(), height.getValue(),
                declaredValue.getValue(), insured.getValue(), extraFee.getValue(), note.getValue());

        AtomicBoolean comparing = new AtomicBoolean(false);
        Runnable refreshResult = () -> {
            if (weight.getValue() == null || weight.getValue().isBlank()) {
                showResultHint(result, null);
                return;
            }
            try {
                if (comparing.get()) {
                    showComparison(result, shipmentUseCase.compare(requestSupplier.get()), serviceSelect, comparing);
                } else {
                    showQuote(result, shipmentUseCase.calculate(serviceSelect.getValue().id(), requestSupplier.get()));
                }
            } catch (DomainException ex) {
                showResultHint(result, ex.getMessage());
            }
        };

        // Hasil diperbarui otomatis (tanpa menunggu tombol) agar pengguna langsung melihat dampak setiap isian.
        for (TextField liveField : List.of(weight, declaredValue, length, width, height, extraFee)) {
            liveField.setValueChangeMode(ValueChangeMode.LAZY);
            liveField.setValueChangeTimeout(450);
            liveField.addValueChangeListener(event -> {
                if (event.isFromClient()) {
                    refreshResult.run();
                }
            });
        }
        insured.addValueChangeListener(event -> {
            if (event.isFromClient()) {
                refreshResult.run();
            }
        });
        serviceSelect.addValueChangeListener(event -> {
            if (event.isFromClient()) {
                refreshResult.run();
            }
        });

        Dialog dialog = new Dialog();
        ProgressBar loadingBar = new ProgressBar();

        Button cancel = new Button("Batal", VaadinIcon.CLOSE.create(), event -> dialog.close());
        Button calculate = new Button("Hitung", VaadinIcon.CALC.create());
        Button compare = new Button("Bandingkan Semua Kurir", VaadinIcon.TRUCK.create());
        Button save = new Button(editing ? "Simpan Perubahan" : "Simpan Estimasi", VaadinIcon.CHECK.create());
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        calculate.addClickListener(event -> {
            comparing.set(false);
            try {
                showQuote(result, shipmentUseCase.calculate(serviceSelect.getValue().id(), requestSupplier.get()));
            } catch (DomainException ex) {
                UiKit.error(ex.getMessage());
            }
        });

        Runnable runCompare = () -> {
            try {
                ShipmentUseCase.Comparison comparison = shipmentUseCase.compare(requestSupplier.get());
                comparing.set(true);
                showComparison(result, comparison, serviceSelect, comparing);
            } catch (DomainException ex) {
                UiKit.error(ex.getMessage());
            }
        };
        compare.addClickListener(event -> runCompare.run());

        save.addClickListener(event -> {
            loadingBar.setVisible(true);
            save.setEnabled(false);
            try {
                User user = requireUser();
                ShippingService selected = serviceSelect.getValue();
                ShipmentRequest request = requestSupplier.get();
                // Validasi dulu sebelum menyimpan file agar tidak ada foto yatim.
                shipmentUseCase.calculate(selected.id(), request);
                String photoPath = storePhotoIfAny(pendingPhotoName.get(), pendingPhotoData.get());
                if (editing) {
                    shipmentUseCase.update(user.getId(), existing.id(), selected.id(), request, photoPath);
                    UiKit.success("Estimasi berhasil diperbarui");
                } else {
                    shipmentUseCase.save(user.getId(), selected.id(), request, photoPath);
                    UiKit.success("Estimasi berhasil disimpan");
                }
                dialog.close();
                refreshAll();
            } catch (DomainException | IOException ex) {
                loadingBar.setVisible(false);
                save.setEnabled(true);
                UiKit.error(ex.getMessage());
            }
        });

        UiKit.buildDialog(dialog, UiKit.icon("calc"),
                editing ? "Ubah Estimasi Pengiriman" : "Hitung Biaya Pengiriman",
                "1020px", loadingBar, layout, cancel, calculate, compare, save);
        dialog.open();

        if (prefill.autoCompare()) {
            runCompare.run();
        } else if (editing || !prefill.weight().isBlank()) {
            refreshResult.run();
        }
    }

    private static Div formSection(String text, String iconName) {
        Div section = new Div(UiKit.icon(iconName), new Span(text));
        section.addClassName("dc-form-section");
        return section;
    }

    private TextField field(String label, String placeholder, String value) {
        TextField field = new TextField(label);
        field.setPlaceholder(placeholder);
        field.setWidthFull();
        field.setValue(value == null ? "" : value);
        return field;
    }

    private static String zeroAsBlank(long value) {
        return value == 0 ? "" : String.valueOf(value);
    }

    private String storePhotoIfAny(String filename, byte[] data) throws IOException {
        if (filename == null || filename.isBlank() || data == null) {
            return null;
        }
        return fileStorage.store("shipments", filename, new ByteArrayInputStream(data));
    }

    /** Petunjuk awal (message == null) atau pesan kendala masukan (mis. berat belum valid). */
    private void showResultHint(Div result, String message) {
        result.removeAll();
        Span text = new Span(message == null
                ? "Isi berat kiriman, hasilnya muncul otomatis di sini. "
                + "Klik \"Bandingkan Semua Kurir\" untuk melihat layanan termurah dan tercepat."
                : message);
        text.addClassName("dc-hint");
        Div box = new Div(UiKit.icon(message == null ? "calc" : "warning"), text);
        box.addClassName("dc-result-empty");
        result.add(box);
    }

    private void showQuote(Div result, ShipmentUseCase.Quote quote) {
        CostBreakdown cost = quote.cost();
        int days = quote.service().tariff().estimatedDays();
        result.removeAll();
        H2 title = new H2("Hasil: " + quote.service().label());
        title.addClassName("dc-result-title");
        result.add(title,
                UiKit.totalCard("Total biaya", presenter.formatMoney(cost.total()),
                        presenter.formatKg(cost.chargeableKg()) + " · tiba " + presenter.formatDays(days)),
                UiKit.row("Berat tagih", presenter.formatKg(cost.chargeableKg()), false),
                UiKit.row("Tarif dasar", presenter.formatMoney(cost.baseFee()), false),
                UiKit.row("Biaya berat", presenter.formatMoney(cost.weightFee()), false),
                UiKit.row("Asuransi", presenter.formatMoney(cost.insuranceFee()), false),
                UiKit.row("Biaya tambahan", presenter.formatMoney(cost.extraFee()), false),
                UiKit.row("Perkiraan tiba", presenter.formatArrival(LocalDate.now(), days), false));
    }

    private void showComparison(
            Div result,
            ShipmentUseCase.Comparison comparison,
            Select<ShippingService> serviceSelect,
            AtomicBoolean comparing
    ) {
        result.removeAll();
        H2 title = new H2("Perbandingan Kurir");
        title.addClassName("dc-result-title");
        result.add(title);

        if (comparison.quotes().isEmpty()) {
            Paragraph none = new Paragraph("Tidak ada layanan yang dapat melayani kiriman ini.");
            none.addClassName("dc-hint");
            result.add(none);
        } else {
            int fastestId = comparison.fastest().map(quote -> quote.service().id()).orElse(-1);
            long cheapestTotal = comparison.quotes().get(0).cost().total();
            Div rank = new Div();
            rank.addClassName("dc-rank");
            int position = 1;
            for (ShipmentUseCase.Quote quote : comparison.quotes()) {
                rank.add(buildRankItem(position, quote, quote.service().id() == fastestId,
                        quote.cost().total() - cheapestTotal, result, serviceSelect, comparing));
                position++;
            }
            result.add(rank);
        }

        if (!comparison.skipped().isEmpty()) {
            Paragraph skipped = new Paragraph("Tidak dapat dihitung: " + String.join("; ", comparison.skipped()));
            skipped.addClassName("dc-hint");
            skipped.getStyle().set("margin-top", "0.6rem");
            result.add(skipped);
        }
    }

    private Div buildRankItem(
            int position,
            ShipmentUseCase.Quote quote,
            boolean fastest,
            long extraVsCheapest,
            Div result,
            Select<ShippingService> serviceSelect,
            AtomicBoolean comparing
    ) {
        Span pos = new Span(String.valueOf(position));
        pos.addClassName("dc-rank-pos");

        int days = quote.service().tariff().estimatedDays();
        Div meta = new Div(
                new Span(presenter.formatDays(days) + " · tiba " + presenter.formatArrival(LocalDate.now(), days)));
        meta.addClassName("dc-rank-meta");
        if (position == 1) {
            meta.add(UiKit.iconBadge(UiKit.icon("piggy-bank"), "Termurah", "green"));
        } else {
            meta.add(UiKit.badge("+" + presenter.formatMoney(extraVsCheapest), "gray"));
        }
        if (fastest) {
            meta.add(UiKit.iconBadge(UiKit.icon("flash"), "Tercepat", "orange"));
        }

        Div main = new Div(UiKit.courierBadge(quote.service().courier(), quote.service().serviceName(),
                quote.service().imagePath(), presenter.initials(quote.service().courier())), meta);
        main.addClassName("dc-rank-main");

        Span money = new Span(presenter.formatMoney(quote.cost().total()));
        money.addClassName("dc-money");
        Button pick = new Button("Pilih", event -> {
            serviceSelect.setValue(quote.service());
            comparing.set(false);
            showQuote(result, quote);
        });
        pick.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_TERTIARY);
        Div price = new Div(money, pick);
        price.addClassName("dc-rank-price");

        Div item = new Div(pos, main, price);
        item.addClassName("dc-rank-item");
        if (position == 1) {
            item.addClassName("dc-rank-item--best");
        }
        return item;
    }

    // ------------------------------------------------------------------
    // Dialog rekomendasi AI
    // ------------------------------------------------------------------

    private void openAiDialog() {
        Dialog dialog = new Dialog();
        ProgressBar loadingBar = new ProgressBar();

        Paragraph hint = new Paragraph(
                "Ceritakan kebutuhan kirimmu dengan bahasa biasa. AI akan memilih layanan dari katalog, "
                        + "lalu DeliveryCost menghitung biayanya. Kamu bisa meninjau hasilnya sebelum disimpan.");
        hint.addClassName("dc-hint");
        hint.getStyle().set("margin", "0");

        TextArea promptArea = new TextArea("Kebutuhan pengiriman");
        promptArea.setPlaceholder(EXAMPLE_BOTH);
        promptArea.setWidthFull();
        promptArea.setMinHeight("110px");
        promptArea.setMaxLength(1000);

        Div chips = new Div(
                UiKit.chip("Paling murah", UiKit.icon("piggy-bank"), () -> promptArea.setValue(EXAMPLE_CHEAP)),
                UiKit.chip("Paling cepat", UiKit.icon("flash"), () -> promptArea.setValue(EXAMPLE_FAST)),
                UiKit.chip("Dua kiriman sekaligus", UiKit.icon("lightbulb"), () -> promptArea.setValue(EXAMPLE_BOTH)));
        chips.addClassName("dc-chips");

        List<ShippingAiUseCase.Preview> previews = new ArrayList<>();
        Grid<ShippingAiUseCase.Preview> previewGrid = new Grid<>(ShippingAiUseCase.Preview.class, false);
        previewGrid.addComponentColumn(item -> UiKit.courierBadge(
                        item.service().courier(), item.service().serviceName(), item.service().imagePath(),
                        presenter.initials(item.service().courier())))
                .setHeader("Layanan").setFlexGrow(2);
        previewGrid.addColumn(item -> item.suggestion().origin() + " → " + item.suggestion().destination())
                .setHeader("Rute").setFlexGrow(2);
        previewGrid.addColumn(item -> presenter.formatKg(item.cost().chargeableKg()))
                .setHeader("Berat").setAutoWidth(true).setFlexGrow(0);
        previewGrid.addComponentColumn(item -> {
            Span money = new Span(presenter.formatMoney(item.cost().total()));
            money.addClassName("dc-money");
            return money;
        }).setHeader("Biaya").setAutoWidth(true).setFlexGrow(0);
        previewGrid.addColumn(item -> item.suggestion().reason()).setHeader("Alasan AI").setFlexGrow(3);
        previewGrid.setWidthFull();
        previewGrid.setHeight("260px");
        previewGrid.setVisible(false);
        GridStyles.apply(previewGrid);

        Span previewTotal = new Span();
        previewTotal.addClassNames("dc-hint");
        previewTotal.getStyle().set("font-weight", "700");
        previewTotal.setVisible(false);

        Button cancel = new Button("Batal", VaadinIcon.CLOSE.create(), event -> dialog.close());
        Button apply = new Button("Tambahkan ke Estimasi", VaadinIcon.PLUS.create());
        apply.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        apply.setEnabled(false);

        Button generate = new Button("Minta Rekomendasi", VaadinIcon.MAGIC.create());
        generate.addThemeVariants(ButtonVariant.LUMO_SUCCESS, ButtonVariant.LUMO_PRIMARY);

        generate.addClickListener(event -> {
            String prompt = promptArea.getValue() == null ? "" : promptArea.getValue().trim();
            if (prompt.isEmpty()) {
                UiKit.error("Kebutuhan pengiriman tidak boleh kosong");
                return;
            }

            UI ui = UI.getCurrent();
            setAiBusy(true, loadingBar, generate, apply, cancel, promptArea);
            ui.setPollInterval(400);

            CompletableFuture.supplyAsync(() -> {
                try {
                    return aiUseCase.recommend(prompt);
                } catch (DomainException ex) {
                    throw new IllegalStateException(ex);
                }
            }).whenComplete((result, error) -> ui.access(() -> {
                try {
                    if (error != null) {
                        UiKit.error("Gagal mendapatkan rekomendasi AI: " + rootMessage(error));
                        return;
                    }
                    previews.clear();
                    previews.addAll(result);
                    previewGrid.setItems(previews);
                    previewGrid.setVisible(true);
                    long total = previews.stream().mapToLong(item -> item.cost().total()).sum();
                    previewTotal.setText("Total " + previews.size() + " saran: " + presenter.formatMoney(total));
                    previewTotal.setVisible(true);
                    UiKit.success("AI menyarankan " + previews.size() + " layanan");
                } finally {
                    setAiBusy(false, loadingBar, generate, apply, cancel, promptArea);
                    apply.setEnabled(!previews.isEmpty());
                    ui.setPollInterval(-1);
                }
            }));
        });

        apply.addClickListener(event -> {
            if (previews.isEmpty()) {
                UiKit.error("Tidak ada saran yang dapat ditambahkan");
                return;
            }
            loadingBar.setVisible(true);
            apply.setEnabled(false);
            generate.setEnabled(false);
            cancel.setEnabled(false);
            try {
                aiUseCase.apply(requireUser().getId(),
                        previews.stream().map(ShippingAiUseCase.Preview::suggestion).toList());
                UiKit.success("Berhasil menambahkan " + previews.size() + " estimasi dari AI");
                dialog.close();
                refreshAll();
            } catch (DomainException ex) {
                loadingBar.setVisible(false);
                apply.setEnabled(true);
                generate.setEnabled(true);
                cancel.setEnabled(true);
                UiKit.error("Validasi gagal: " + ex.getMessage());
            }
        });

        Div actionRow = new Div(generate);
        actionRow.getStyle().set("display", "flex").set("justify-content", "flex-end").set("gap", "0.5rem");

        Div body = new Div(hint, promptArea, chips, actionRow, previewGrid, previewTotal);
        body.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "0.75rem");

        UiKit.buildDialog(dialog, VaadinIcon.MAGIC.create(), "Rekomendasi Layanan dengan AI", "780px",
                loadingBar, body, cancel, apply);
        dialog.open();
    }

    private void setAiBusy(
            boolean busy,
            ProgressBar loadingBar,
            Button generate,
            Button apply,
            Button cancel,
            TextArea promptArea
    ) {
        loadingBar.setVisible(busy);
        generate.setEnabled(!busy);
        generate.setText(busy ? "Memproses..." : "Minta Rekomendasi");
        apply.setEnabled(false);
        cancel.setEnabled(!busy);
        promptArea.setReadOnly(busy);
    }

    /** Pesan dari penyebab terdalam (membuka CompletionException dan pembungkus IllegalStateException). */
    private static String rootMessage(Throwable error) {
        Throwable current = error;
        while (current.getCause() != null && !(current instanceof DomainException)) {
            current = current.getCause();
        }
        return current.getMessage();
    }
}
