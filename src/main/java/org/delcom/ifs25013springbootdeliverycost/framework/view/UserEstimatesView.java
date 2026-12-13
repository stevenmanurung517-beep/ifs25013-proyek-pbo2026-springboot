package org.delcom.ifs25013springbootdeliverycost.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25013springbootdeliverycost.adapter.presenter.ShippingPresenter;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShipmentEstimate;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.ShipmentSort;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.User;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.EntityNotFoundException;
import org.delcom.ifs25013springbootdeliverycost.framework.auth.AuthSession;
import org.delcom.ifs25013springbootdeliverycost.usecase.ShipmentUseCase;
import org.delcom.ifs25013springbootdeliverycost.usecase.UserUseCase;

import java.util.List;

/**
 * Halaman admin: meninjau estimasi pengiriman milik pengguna lain (read-only).
 */
@Route(value = "user-estimates", layout = MainLayout.class)
@PageTitle("Estimasi Pengguna - DeliveryCost")
public class UserEstimatesView extends Div implements HasUrlParameter<Integer>, BeforeEnterObserver {

    private final UserUseCase userUseCase;
    private final ShipmentUseCase shipmentUseCase;
    private final ShippingPresenter presenter;
    private final Grid<ShipmentEstimate> grid = new Grid<>(ShipmentEstimate.class, false);
    private final Div headHolder = new Div();
    private final Div statsHolder = new Div();
    private final Div badgesHolder = new Div();
    private final Paragraph empty = new Paragraph("Pengguna ini belum menyimpan estimasi.");

    public UserEstimatesView(UserUseCase userUseCase, ShipmentUseCase shipmentUseCase, ShippingPresenter presenter) {
        this.userUseCase = userUseCase;
        this.shipmentUseCase = shipmentUseCase;
        this.presenter = presenter;

        addClassName("dc-page");

        empty.addClassName("dc-muted");
        badgesHolder.addClassName("dc-badge-row");

        grid.addComponentColumn(estimate -> {
            if (estimate.photoPath() == null || estimate.photoPath().isBlank()) {
                return new Span("-");
            }
            return ImagePreviewDialog.clickableThumbnail(
                    "/uploads/" + estimate.photoPath(), "Foto barang kiriman", "44px");
        }).setHeader("Foto").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(ShipmentEstimate::id).setHeader("ID").setAutoWidth(true).setFlexGrow(0);
        grid.addComponentColumn(estimate -> UiKit.courierBadge(
                        estimate.shipment().service().courier(),
                        estimate.shipment().service().serviceName(),
                        null,
                        presenter.initials(estimate.shipment().service().courier())))
                .setHeader("Layanan").setAutoWidth(true).setFlexGrow(1);
        grid.addComponentColumn(estimate -> UiKit.routeLine(
                        estimate.shipment().route().origin(), estimate.shipment().route().destination()))
                .setHeader("Rute").setAutoWidth(true).setFlexGrow(1);
        grid.addColumn(estimate -> presenter.formatKg(estimate.shipment().cost().chargeableKg()))
                .setHeader("Berat Tagih").setAutoWidth(true).setFlexGrow(0);
        grid.addComponentColumn(estimate -> {
            Span money = new Span(presenter.formatMoney(estimate.totalCost()));
            money.addClassName("dc-money");
            return money;
        }).setHeader("Total Biaya").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(presenter::formatCreatedAt).setHeader("Dibuat").setAutoWidth(true).setFlexGrow(0);
        grid.setWidthFull();
        grid.setMinHeight("260px");
        grid.setHeight("min(70vh, 640px)");
        GridStyles.apply(grid);

        Div card = new Div(badgesHolder, empty, grid);
        card.addClassName("dc-card");
        card.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "0.7rem");
        add(headHolder, statsHolder, card);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        User current = AuthSession.currentUser().orElse(null);
        if (current == null || !current.isAdmin()) {
            event.forwardTo(DashboardView.class);
        }
    }

    @Override
    public void setParameter(BeforeEvent event, Integer userId) {
        User current = AuthSession.currentUser().orElse(null);
        if (current == null || !current.isAdmin()) {
            return;
        }
        try {
            User owner = userUseCase.getUser(userId);
            List<ShipmentEstimate> estimates = shipmentUseCase.list(userId, "", "", ShipmentSort.NEWEST_FIRST);
            ShipmentUseCase.Summary data = shipmentUseCase.summary(userId);

            Button back = new Button("Kembali ke Daftar", VaadinIcon.ARROW_LEFT.create(),
                    click -> UI.getCurrent().navigate(UsersView.class));
            back.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
            headHolder.removeAll();
            headHolder.add(UiKit.pageHeader(VaadinIcon.CUBES.create(),
                    "Estimasi milik " + owner.getFullName(),
                    "@" + owner.getUsername() + " · tampilan hanya-lihat untuk admin.", back));

            statsHolder.removeAll();
            statsHolder.addClassName("dc-stats");
            statsHolder.add(
                    UiKit.statCard("Jumlah Estimasi", new Span(String.valueOf(data.count())), "tersimpan",
                            VaadinIcon.CUBES.create(), "blue"),
                    UiKit.statCard("Total Biaya", new Span(presenter.formatMoney(data.totalCost())),
                            "akumulasi kiriman", VaadinIcon.COIN_PILES.create(), "navy"),
                    UiKit.statCard("Rata-rata", new Span(presenter.formatMoney(data.averageCost())),
                            "per kiriman", VaadinIcon.SCALE.create(), "orange"),
                    UiKit.statCard("Termurah", new Span(presenter.formatMoney(data.lowestCost())),
                            "kiriman paling hemat", VaadinIcon.TRUCK.create(), "green"));

            badgesHolder.removeAll();
            for (ShipmentUseCase.CourierShare share : shipmentUseCase.courierBreakdown(userId)) {
                badgesHolder.add(UiKit.badge(share.courier() + " · " + share.count() + "x", "blue"));
            }
            badgesHolder.setVisible(badgesHolder.getChildren().findAny().isPresent());
            grid.setItems(estimates);
            empty.setVisible(estimates.isEmpty());
            grid.setVisible(!estimates.isEmpty());
        } catch (EntityNotFoundException ex) {
            event.forwardTo(UsersView.class);
        }
    }
}
