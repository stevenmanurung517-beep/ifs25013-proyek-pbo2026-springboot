package org.delcom.ifs25013springbootdeliverycost.framework.view;

import com.vaadin.flow.component.page.LoadingIndicatorConfiguration;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.jsoup.nodes.DataNode;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

/**
 * Konfigurasi global: indikator loading serta dasar aksesibilitas dan SEO
 * pada dokumen HTML awal (judul, deskripsi, landmark main, heading, dan label indikator koneksi).
 */
@Component
public class LoadingIndicatorInitListener implements VaadinServiceInitListener {

    private static final String APP_TITLE = "DeliveryCost - Kalkulator Biaya Pengiriman";
    private static final String APP_DESCRIPTION =
            "DeliveryCost adalah kalkulator biaya pengiriman untuk menghitung ongkir, "
                    + "membandingkan kurir, dan mendapat rekomendasi layanan dari AI.";

    private static final String STYLE = "style";

    /**
     * Layar pembuka yang ikut terkirim bersama HTML awal, sehingga ada konten yang langsung tampil
     * sementara JavaScript Vaadin masih diunduh dan tampilan pertama dibuat server. Layar ini tetap
     * berada di belakang aplikasi (z-index -1), hilang begitu halaman login atau layout aplikasi
     * benar-benar muncul, dan menghilang sendiri setelah 25 detik sebagai pengaman.
     */
    private static final String SPLASH_CSS =
            "#dc-splash{position:fixed;top:0;right:0;bottom:0;left:0;z-index:-1;display:flex;"
                    + "flex-direction:column;align-items:center;justify-content:center;gap:10px;"
                    + "background:#F8FAFC;color:#0B1F3A;font:700 22px system-ui,sans-serif;"
                    + "animation:dc-splash-out .01s linear 25s forwards}"
                    + "#dc-splash span{font-weight:400;font-size:15px;color:#475569}"
                    + "html:has(.dc-auth,vaadin-app-layout) #dc-splash{display:none}"
                    + "@keyframes dc-splash-out{to{opacity:0;visibility:hidden}}";

    /** Memberi nama aksesibel pada indikator koneksi bawaan Vaadin begitu elemennya muncul. */
    private static final String ACCESSIBILITY_SCRIPT = """
            (function () {
              var apply = function () {
                document.querySelectorAll('vaadin-connection-indicator').forEach(function (el) {
                  if (!el.hasAttribute('role')) { el.setAttribute('role', 'region'); }
                  if (!el.hasAttribute('aria-label')) { el.setAttribute('aria-label', 'Status koneksi'); }
                });
              };
              apply();
              new MutationObserver(apply).observe(document.documentElement, { childList: true, subtree: true });
            })();
            """;

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.getSource().addUIInitListener(uiEvent -> {
            LoadingIndicatorConfiguration conf = uiEvent.getUI().getLoadingIndicatorConfiguration();
            conf.setApplyDefaultTheme(true);
            conf.setFirstDelay(150);
            conf.setSecondDelay(600);
            conf.setThirdDelay(1500);
            uiEvent.getUI().getPage().executeJs(ACCESSIBILITY_SCRIPT);
        });

        event.addIndexHtmlRequestListener(response -> {
            Document document = response.getDocument();
            Element head = document.head();
            if (head.getElementsByTag("title").isEmpty()) {
                head.appendElement("title").text(APP_TITLE);
            }
            if (head.select("meta[name=description]").isEmpty()) {
                head.appendElement("meta").attr("name", "description").attr("content", APP_DESCRIPTION);
            }
            Element html = document.selectFirst("html");
            if (html != null) {
                html.attr("lang", "id");
            }

            Element outlet = document.getElementById("outlet");
            if (outlet != null && !"main".equals(outlet.parent() == null ? "" : outlet.parent().tagName())) {
                Element main = new Element("main");
                main.attr(STYLE, "height:100%;width:100%");
                outlet.replaceWith(main);
                main.appendElement("h1")
                        .attr(STYLE, "position:absolute;width:1px;height:1px;overflow:hidden;clip:rect(0,0,0,0)")
                        .text(APP_TITLE);
                main.appendChild(outlet);

                head.appendElement(STYLE).appendChild(new DataNode(SPLASH_CSS));
                Element splash = main.appendElement("div").attr("id", "dc-splash").attr("role", "status");
                splash.appendText("DeliveryCost");
                splash.appendElement("span").text("Memuat aplikasi...");
            }
        });
    }
}