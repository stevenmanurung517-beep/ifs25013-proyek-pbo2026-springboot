package org.delcom.ifs25013springbootdeliverycost.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.server.streams.UploadHandler;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Pembantu tampilan yang dipakai bersama oleh semua view (notifikasi, dialog, kartu, badge kurir, upload).
 */
final class UiKit {

    /** Warna latar logo kurir (semua cukup gelap untuk teks putih, kontras >= 4.5:1). */
    private static final String[] COURIER_COLORS = {
            "#1D4ED8", "#0F766E", "#6D28D9", "#BE123C", "#B45309", "#0369A1", "#4D7C0F", "#334155"
    };

    private UiKit() {
    }

    /** Ikon dari kumpulan ikon Vaadin berdasarkan nama (mis. {@code "flash"}); dihiasi aria-hidden. */
    static Icon icon(String name) {
        Icon icon = new Icon("vaadin", name);
        icon.getElement().setAttribute("aria-hidden", "true");
        return icon;
    }

    // ------------------------------------------------------------------
    // Notifikasi
    // ------------------------------------------------------------------

    static void success(String message) {
        Notification notification = Notification.show(message, 3000, Notification.Position.BOTTOM_START);
        notification.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    static void error(String message) {
        Notification notification = Notification.show(message, 4500, Notification.Position.BOTTOM_START);
        notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    // ------------------------------------------------------------------
    // Dialog (header navy beraksen oranye, footer abu-abu, tombol di kanan)
    // ------------------------------------------------------------------

    static void buildDialog(
            Dialog dialog,
            String title,
            String width,
            ProgressBar loadingBar,
            Component bodyContent,
            Button... footerButtons
    ) {
        buildDialog(dialog, icon("truck"), title, width, loadingBar, bodyContent, footerButtons);
    }

    static void buildDialog(
            Dialog dialog,
            Icon titleIcon,
            String title,
            String width,
            ProgressBar loadingBar,
            Component bodyContent,
            Button... footerButtons
    ) {
        dialog.setWidth(width);
        dialog.setMaxWidth("95vw");
        dialog.setResizable(false);
        dialog.getElement().setAttribute("aria-label", title);

        Span headerTitle = new Span(title);
        headerTitle.addClassName("dc-dialog-title");
        Div header = new Div(titleIcon, headerTitle);
        header.addClassName("dc-dialog-header");

        loadingBar.setIndeterminate(true);
        loadingBar.setVisible(false);
        loadingBar.getStyle().set("margin", "0").set("height", "4px");

        Div body = new Div(bodyContent);
        body.addClassName("dc-dialog-body");

        Div footer = new Div();
        footer.addClassName("dc-dialog-footer");
        footer.add(footerButtons);

        Div shell = new Div(header, loadingBar, body, footer);
        shell.getStyle()
                .set("display", "flex")
                .set("flex-direction", "column")
                .set("width", "100%")
                .set("overflow", "hidden")
                .set("border-radius", "14px")
                .set("background", "#FFFFFF");

        dialog.removeAll();
        dialog.add(shell);
        removeOverlayPadding(dialog);
    }

    static void removeOverlayPadding(Dialog dialog) {
        dialog.addOpenedChangeListener(event -> {
            if (event.isOpened()) {
                dialog.getElement().executeJs("""
                        const overlay = this.$.overlay;
                        if (!overlay || !overlay.shadowRoot) {
                          return;
                        }
                        const content = overlay.shadowRoot.querySelector('[part="content"]');
                        if (content) {
                          content.style.padding = '0';
                          content.style.overflow = 'visible';
                          content.style.maxHeight = 'none';
                        }
                        const overlayPart = overlay.shadowRoot.querySelector('[part="overlay"]');
                        if (overlayPart) {
                          overlayPart.style.padding = '0';
                          overlayPart.style.overflow = 'hidden';
                        }
                        """);
            }
        });
    }

    // ------------------------------------------------------------------
    // Judul halaman, kartu, baris rincian, badge, chip, keadaan kosong
    // ------------------------------------------------------------------

    /** Judul halaman: ikon bergradasi, H1, subjudul, dan tombol aksi di kanan. */
    static Div pageHeader(Icon pageIcon, String title, String subtitle, Component... actions) {
        Div iconBox = new Div(pageIcon);
        iconBox.addClassName("dc-pagehead-icon");
        iconBox.getElement().setAttribute("aria-hidden", "true");

        H1 heading = new H1(title);
        heading.addClassName("dc-pagehead-title");
        Paragraph sub = new Paragraph(subtitle);
        sub.addClassName("dc-pagehead-sub");
        Div text = new Div(heading, sub);
        text.addClassName("dc-pagehead-text");

        Div head = new Div(iconBox, text);
        head.addClassName("dc-pagehead");
        if (actions.length > 0) {
            Div actionBox = new Div(actions);
            actionBox.addClassName("dc-pagehead-actions");
            head.add(actionBox);
        }
        return head;
    }

    /** Kartu ringkasan dashboard. {@code tone} salah satu: blue, orange, green, navy. */
    static Div statCard(String label, Span value, String caption, Icon statIcon, String tone) {
        Div iconBox = new Div(statIcon);
        iconBox.addClassName("dc-stat-icon");
        iconBox.getElement().setAttribute("aria-hidden", "true");

        Span labelText = new Span(label);
        labelText.addClassName("dc-stat-label");
        value.addClassName("dc-stat-value");
        Span captionText = new Span(caption);
        captionText.addClassName("dc-stat-caption");

        Div text = new Div(labelText, value, captionText);
        Div card = new Div(iconBox, text);
        card.addClassNames("dc-stat", "dc-stat--" + tone);
        return card;
    }

    /** Satu baris rincian "label ... nilai". */
    static Div row(String label, String value, boolean total) {
        Span left = new Span(label);
        left.addClassName("dc-row-label");
        Span right = new Span(value);
        right.addClassName("dc-row-value");
        Div row = new Div(left, right);
        row.addClassName("dc-row");
        if (total) {
            row.addClassName("dc-row--total");
        }
        return row;
    }

    /** Kartu total biaya besar (dipakai pada hasil hitung dan rincian). */
    static Div totalCard(String label, String value, String sub) {
        Span labelText = new Span(label);
        labelText.addClassName("dc-total-label");
        Span valueText = new Span(value);
        valueText.addClassName("dc-total-value");
        Span subText = new Span(sub);
        subText.addClassName("dc-total-sub");
        Div card = new Div(labelText, valueText, subText);
        card.addClassName("dc-total-card");
        return card;
    }

    static Span badge(String text, String tone) {
        Span badge = new Span(text);
        badge.addClassNames("dc-badge", "dc-badge--" + tone);
        return badge;
    }

    /** Badge dengan ikon kecil di depan teks. */
    static Span iconBadge(Icon badgeIcon, String text, String tone) {
        Span badge = new Span(badgeIcon, new Span(text));
        badge.addClassNames("dc-badge", "dc-badge--" + tone);
        return badge;
    }

    /** Tombol kecil berbentuk pil (dipakai untuk contoh prompt AI). */
    static NativeButton chip(String text, Icon chipIcon, Runnable action) {
        NativeButton chip = new NativeButton(text, event -> action.run());
        chip.addComponentAsFirst(chipIcon);
        chip.addClassName("dc-chip");
        chip.getElement().setAttribute("type", "button");
        return chip;
    }

    /** Keadaan kosong beraksen: ikon, judul, penjelasan, dan tombol ajakan. */
    static Div emptyState(Icon emptyIcon, String title, String text, Component... actions) {
        Div iconBox = new Div(emptyIcon);
        iconBox.addClassName("dc-empty-icon");
        iconBox.getElement().setAttribute("aria-hidden", "true");
        H3 heading = new H3(title);
        heading.addClassName("dc-empty-title");
        Paragraph description = new Paragraph(text);
        description.addClassName("dc-empty-text");
        Div box = new Div(iconBox, heading, description);
        if (actions.length > 0) {
            Div actionBox = new Div(actions);
            actionBox.addClassName("dc-empty-actions");
            box.add(actionBox);
        }
        box.addClassName("dc-empty");
        return box;
    }

    /** Rute "asal → tujuan" dengan ikon panah beraksen oranye. */
    static Div routeLine(String origin, String destination) {
        Div route = new Div(new Span(origin), icon("arrow-right"), new Span(destination));
        route.addClassName("dc-route");
        return route;
    }

    // ------------------------------------------------------------------
    // Kurir
    // ------------------------------------------------------------------

    /** Logo kurir (gambar bila ada, selain itu inisial berwarna) + nama kurir dan layanan. */
    static Div courierBadge(String courier, String serviceName, String imagePath, String initials) {
        Div logo = courierLogo(courier, imagePath, initials);

        Span name = new Span(courier);
        name.addClassName("dc-courier-name");
        Span sub = new Span(serviceName);
        sub.addClassName("dc-courier-sub");
        Div text = new Div(name, sub);
        text.getStyle().set("min-width", "0");

        Div wrapper = new Div(logo, text);
        wrapper.addClassName("dc-courier");
        return wrapper;
    }

    static Div courierLogo(String courier, String imagePath, String initials) {
        Div logo = new Div();
        logo.addClassName("dc-courier-logo");
        if (imagePath != null && !imagePath.isBlank()) {
            Image image = new Image("/uploads/" + imagePath, "Logo " + courier);
            logo.add(image);
        } else {
            logo.setText(initials);
            logo.getStyle().set("background", colorFor(courier));
        }
        return logo;
    }

    static String colorFor(String courier) {
        int hash = courier == null ? 0 : courier.toLowerCase().hashCode();
        return COURIER_COLORS[Math.floorMod(hash, COURIER_COLORS.length)];
    }

    /** Satu baris grafik batang "biaya per kurir". {@code percent} 0-100 adalah lebar batang. */
    static Div courierBar(String courier, String initials, String detail, int percent, String amount) {
        Span name = new Span(courier);
        name.addClassName("dc-bar-name");
        Span count = new Span(detail);
        count.addClassName("dc-bar-count");
        Div texts = new Div(name, count);
        texts.getStyle().set("min-width", "0");
        Div label = new Div(courierLogo(courier, null, initials), texts);
        label.addClassName("dc-bar-label");

        Div fill = new Div();
        fill.addClassName("dc-bar-fill");
        fill.getStyle().set("width", Math.max(3, Math.min(100, percent)) + "%");
        Div track = new Div(fill);
        track.addClassName("dc-bar-track");

        Span money = new Span(amount);
        money.addClassName("dc-bar-amount");

        Div row = new Div(label, track, money);
        row.addClassName("dc-bar-row");
        return row;
    }

    /** Satu baris perbandingan berat. {@code percent} 0-100 adalah lebar batang. */
    static Div weightRow(String label, String value, int percent, boolean charged) {
        Span name = new Span(label);
        Div fill = new Div();
        fill.addClassName("dc-weight-fill");
        if (charged) {
            fill.addClassName("dc-weight-fill--charged");
        }
        fill.getStyle().set("width", Math.max(2, Math.min(100, percent)) + "%");
        Div track = new Div(fill);
        track.addClassName("dc-weight-track");
        Span amount = new Span(value);
        amount.addClassName("dc-weight-value");
        Div row = new Div(name, track, amount);
        row.addClassName("dc-weight-row");
        return row;
    }

    /** Avatar bulat kecil untuk daftar pengguna (foto bila ada, selain itu huruf awal). */
    static Div miniAvatar(String photoPath, String fullName, String username) {
        Div avatar = new Div();
        avatar.addClassName("dc-mini-avatar");
        if (photoPath != null && !photoPath.isBlank()) {
            avatar.add(new Image("/uploads/" + photoPath, "Foto " + fullName));
        } else {
            avatar.setText(avatarInitial(fullName, username));
        }
        return avatar;
    }

    // ------------------------------------------------------------------
    // Upload gambar
    // ------------------------------------------------------------------

    static Upload imageUpload(AtomicReference<String> pendingName, AtomicReference<byte[]> pendingData) {
        Upload upload = new Upload(UploadHandler.inMemory((metadata, data) -> {
            pendingName.set(metadata.fileName());
            pendingData.set(data);
        }));
        upload.setAcceptedMimeTypes("image/png", "image/jpeg", "image/webp");
        upload.setAcceptedFileExtensions(".png", ".jpg", ".jpeg", ".webp");
        upload.setMaxFiles(1);
        upload.setWidthFull();
        return upload;
    }

    /** Nama tampilan pengguna untuk avatar (huruf awal nama lengkap atau username). */
    static String avatarInitial(String fullName, String username) {
        String source = fullName == null || fullName.isBlank() ? username : fullName;
        return source.substring(0, 1).toUpperCase();
    }

    // ------------------------------------------------------------------
    // Browser: unduh file dan salin teks (dijalankan di sisi klien)
    // ------------------------------------------------------------------

    /** Memicu unduhan file teks di browser pengguna tanpa endpoint server tambahan. */
    static void downloadText(String filename, String content, String mimeType) {
        UI.getCurrent().getPage().executeJs("""
                const blob = new Blob([$0], {type: $2});
                const url = URL.createObjectURL(blob);
                const link = document.createElement('a');
                link.href = url;
                link.download = $1;
                document.body.appendChild(link);
                link.click();
                link.remove();
                setTimeout(() => URL.revokeObjectURL(url), 1000);
                """, content, filename, mimeType);
    }

    /** Menyalin teks ke clipboard; memakai cara cadangan bila halaman tidak berada di konteks aman. */
    static void copyToClipboard(String text) {
        UI.getCurrent().getPage().executeJs("""
                const text = $0;
                const fallback = () => {
                  const area = document.createElement('textarea');
                  area.value = text;
                  document.body.appendChild(area);
                  area.select();
                  document.execCommand('copy');
                  area.remove();
                };
                if (navigator.clipboard && window.isSecureContext) {
                  navigator.clipboard.writeText(text).catch(fallback);
                } else {
                  fallback();
                }
                """, text);
    }
}
