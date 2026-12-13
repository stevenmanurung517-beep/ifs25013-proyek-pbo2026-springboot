package org.delcom.ifs25013springbootdeliverycost.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;

/**
 * Kerangka halaman login/registrasi: panel merek bertema pengiriman di kiri, kartu form di kanan.
 */
final class AuthPage {

    private AuthPage() {
    }

    static Div wrap(Component formCard) {
        Image logo = new Image("icons/icon.png", "");
        logo.getElement().setAttribute("aria-hidden", "true");
        Span name = new Span("DeliveryCost");
        Div logoRow = new Div(logo, name);
        logoRow.addClassName("dc-auth-logo");

        Span headline = new Span("Hitung ongkir dengan tepat, pilih kurir yang paling hemat.");
        headline.addClassName("dc-auth-headline");

        Div features = new Div(
                feature(VaadinIcon.CALC, "Biaya dihitung dari berat aktual, berat volumetrik, asuransi, dan biaya tambahan."),
                feature(VaadinIcon.TRUCK, "Bandingkan semua kurir dan layanan dalam satu klik, termurah tampil paling atas."),
                feature(VaadinIcon.MAGIC, "Ceritakan kebutuhan kirimmu, AI merekomendasikan layanan yang cocok.")
        );
        features.addClassName("dc-auth-list");

        Div brand = new Div(logoRow, headline, features);
        brand.addClassName("dc-auth-brand");

        Div panel = new Div(formCard);
        panel.addClassName("dc-auth-panel");

        Div page = new Div(brand, panel);
        page.addClassName("dc-auth");
        return page;
    }

    private static Div feature(VaadinIcon icon, String text) {
        Icon check = icon.create();
        check.getElement().setAttribute("aria-hidden", "true");
        Span label = new Span(text);
        Div item = new Div(check, label);
        item.addClassName("dc-auth-list-item");
        return item;
    }
}