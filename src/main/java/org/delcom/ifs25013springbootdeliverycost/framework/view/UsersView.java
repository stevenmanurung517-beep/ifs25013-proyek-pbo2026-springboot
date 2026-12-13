package org.delcom.ifs25013springbootdeliverycost.framework.view;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25013springbootdeliverycost.adapter.presenter.ShippingPresenter;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.User;
import org.delcom.ifs25013springbootdeliverycost.framework.auth.AuthSession;
import org.delcom.ifs25013springbootdeliverycost.usecase.ShipmentUseCase;
import org.delcom.ifs25013springbootdeliverycost.usecase.UserUseCase;

import java.util.List;
import java.util.Locale;

/**
 * Halaman admin: daftar pengguna beserta ringkasan estimasi masing-masing.
 */
@Route(value = "users", layout = MainLayout.class)
@PageTitle("Daftar Pengguna - DeliveryCost")
public class UsersView extends Div implements BeforeEnterObserver {

    private final UserUseCase userUseCase;
    private final ShipmentUseCase shipmentUseCase;
    private final ShippingPresenter presenter;
    private final Grid<User> grid = new Grid<>(User.class, false);
    private final TextField searchField = new TextField();
    private final Paragraph statusLabel = new Paragraph();
    private final Span statUsers = new Span("0");
    private final Span statAdmins = new Span("0");
    private final Span statEstimates = new Span("0");

    public UsersView(UserUseCase userUseCase, ShipmentUseCase shipmentUseCase, ShippingPresenter presenter) {
        this.userUseCase = userUseCase;
        this.shipmentUseCase = shipmentUseCase;
        this.presenter = presenter;
        addClassName("dc-page");

        configureGrid();

        searchField.setPlaceholder("Cari nama atau username...");
        searchField.getElement().setAttribute("aria-label", "Cari pengguna");
        searchField.setPrefixComponent(VaadinIcon.SEARCH.create());
        searchField.setClearButtonVisible(true);
        searchField.setWidthFull();
        searchField.addKeyPressListener(Key.ENTER, event -> refresh());
        searchField.addValueChangeListener(event -> {
            if (event.isFromClient() && (event.getValue() == null || event.getValue().isBlank())) {
                refresh();
            }
        });
        Button searchButton = new Button("Cari", VaadinIcon.SEARCH.create(), event -> refresh());
        searchButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Div searchBox = new Div(searchField);
        searchBox.addClassName("grow");
        Div toolbar = new Div(searchBox, searchButton);
        toolbar.addClassName("dc-toolbar");

        statusLabel.addClassName("dc-muted");

        Div head = UiKit.pageHeader(VaadinIcon.USERS.create(), "Daftar Pengguna",
                "Admin dapat membuka estimasi pengiriman pengguna lain (hanya melihat).");
        Div stats = new Div(
                UiKit.statCard("Pengguna", statUsers, "akun terdaftar", VaadinIcon.USERS.create(), "blue"),
                UiKit.statCard("Admin", statAdmins, "pengelola sistem", VaadinIcon.USER_STAR.create(), "orange"),
                UiKit.statCard("Total Estimasi", statEstimates, "dari semua pengguna",
                        VaadinIcon.CUBES.create(), "green"));
        stats.addClassName("dc-stats");

        Div card = new Div(toolbar, statusLabel, grid);
        card.addClassName("dc-card");
        card.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "0.7rem");
        add(head, stats, card);
        refresh();
    }

    private void configureGrid() {
        grid.addComponentColumn(user -> {
            Span name = new Span(user.getFullName());
            name.addClassName("dc-user-name");
            Span handle = new Span("@" + user.getUsername());
            handle.addClassName("dc-user-handle");
            Div text = new Div(name, handle);
            text.addClassName("dc-cell-stack");
            Div cell = new Div(UiKit.miniAvatar(user.getPhotoPath(), user.getFullName(), user.getUsername()), text);
            cell.addClassName("dc-user-cell");
            return cell;
        }).setHeader("Pengguna").setFlexGrow(2);
        grid.addColumn(User::getId).setHeader("ID").setAutoWidth(true).setFlexGrow(0);
        grid.addComponentColumn(user -> user.isAdmin() ? UiKit.badge("ADMIN", "orange") : UiKit.badge("PENGGUNA", "blue"))
                .setHeader("Peran").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(user -> shipmentUseCase.summary(user.getId()).count() + " estimasi")
                .setHeader("Estimasi").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(user -> presenter.formatMoney(shipmentUseCase.summary(user.getId()).totalCost()))
                .setHeader("Total Biaya").setAutoWidth(true).setFlexGrow(0);
        grid.addComponentColumn(user -> {
            Button open = new Button("Lihat Estimasi", VaadinIcon.EYE.create(), event ->
                    UI.getCurrent().navigate(UserEstimatesView.class, user.getId()));
            open.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
            return open;
        }).setHeader("Aksi").setAutoWidth(true).setFlexGrow(0);

        grid.setWidthFull();
        grid.setMinHeight("260px");
        grid.setHeight("min(70vh, 640px)");
        GridStyles.apply(grid);
    }

    private void refresh() {
        List<User> all = userUseCase.listUsers();
        String keyword = searchField.getValue() == null ? "" : searchField.getValue().trim().toLowerCase(Locale.ROOT);
        List<User> filtered = all.stream()
                .filter(user -> keyword.isEmpty()
                        || user.getFullName().toLowerCase(Locale.ROOT).contains(keyword)
                        || user.getUsername().toLowerCase(Locale.ROOT).contains(keyword))
                .toList();
        grid.setItems(filtered);
        statUsers.setText(String.valueOf(all.size()));
        statAdmins.setText(String.valueOf(all.stream().filter(User::isAdmin).count()));
        statEstimates.setText(String.valueOf(all.stream()
                .mapToInt(user -> shipmentUseCase.summary(user.getId()).count()).sum()));
        statusLabel.setText(filtered.size() + " dari " + all.size() + " pengguna ditampilkan");
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        User current = AuthSession.currentUser().orElse(null);
        if (current == null || !current.isAdmin()) {
            event.forwardTo(DashboardView.class);
        }
    }
}
