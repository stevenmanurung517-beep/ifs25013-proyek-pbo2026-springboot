package org.delcom.ifs25013springbootdeliverycost.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Modal untuk menampilkan gambar dalam ukuran diperbesar dengan fitur zoom interaktif.
 */
final class ImagePreviewDialog {

    private ImagePreviewDialog() {
    }

    static void open(String imageUrl, String alt) {
        if (imageUrl == null || imageUrl.isBlank()) {
            return;
        }

        String title = alt == null || alt.isBlank() ? "Pratinjau Gambar" : alt;

        Span headerTitle = new Span(title);
        headerTitle.addClassName("dc-dialog-title");

        Span headerHint = new Span("Klik gambar untuk memperbesar / memperkecil");
        headerHint.getStyle()
                .set("margin-top", "0.2rem")
                .set("color", "#BFDBFE")
                .set("font-size", "0.8rem")
                .set("display", "block");

        Div header = new Div(headerTitle, headerHint);
        header.addClassName("dc-dialog-header");

        Image image = new Image(imageUrl, title);
        image.getStyle()
                .set("display", "block")
                .set("max-width", "100%")
                .set("max-height", "68vh")
                .set("width", "auto")
                .set("height", "auto")
                .set("object-fit", "contain")
                .set("border-radius", "8px")
                .set("cursor", "zoom-in")
                .set("transition", "transform 0.25s ease")
                .set("user-select", "none");
        image.getElement().setAttribute("title", "Klik untuk zoom");

        Div imageWrapper = new Div(image);
        imageWrapper.getStyle()
                .set("display", "flex")
                .set("justify-content", "center")
                .set("align-items", "center")
                .set("overflow", "auto")
                .set("max-height", "70vh")
                .set("max-width", "min(88vw, 860px)")
                .set("width", "100%")
                .set("box-sizing", "border-box");

        Div body = new Div(imageWrapper);
        body.getStyle()
                .set("display", "flex")
                .set("justify-content", "center")
                .set("align-items", "center")
                .set("background", "#FFFFFF")
                .set("padding", "1rem 1.25rem")
                .set("box-sizing", "border-box")
                .set("width", "100%")
                .set("overflow", "hidden");

        Dialog dialog = new Dialog();
        dialog.setCloseOnEsc(true);
        dialog.setCloseOnOutsideClick(true);
        dialog.setResizable(false);
        dialog.setMaxWidth("95vw");

        AtomicReference<Double> currentScale = new AtomicReference<>(1.0);

        Runnable applyScale = () -> {
            double scale = currentScale.get();
            if (scale <= 1.0) {
                currentScale.set(1.0);
                image.getStyle()
                        .set("transform", "scale(1)")
                        .set("cursor", "zoom-in");
            } else {
                image.getStyle()
                        .set("transform", "scale(" + scale + ")")
                        .set("transform-origin", "center center")
                        .set("cursor", "zoom-out");
            }
        };

        image.addClickListener(event -> {
            if (currentScale.get() > 1.0) {
                currentScale.set(1.0);
            } else {
                currentScale.set(1.8);
            }
            applyScale.run();
        });

        Button zoomOutButton = new Button("Perkecil", VaadinIcon.SEARCH.create(), event -> {
            currentScale.set(Math.max(currentScale.get() - 0.4, 1.0));
            applyScale.run();
        });

        Button zoomInButton = new Button("Perbesar", VaadinIcon.PLUS.create(), event -> {
            currentScale.set(Math.min(currentScale.get() + 0.4, 3.0));
            applyScale.run();
        });

        Button closeButton = new Button("Tutup", VaadinIcon.CLOSE.create(), event -> dialog.close());
        closeButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Div footer = new Div(zoomOutButton, zoomInButton, closeButton);
        footer.addClassName("dc-dialog-footer");

        Div shell = new Div(header, body, footer);
        shell.getStyle()
                .set("display", "flex")
                .set("flex-direction", "column")
                .set("width", "100%")
                .set("overflow", "hidden")
                .set("border-radius", "12px")
                .set("background", "#FFFFFF");

        dialog.removeAll();
        dialog.add(shell);
        UiKit.removeOverlayPadding(dialog);
        dialog.open();
    }

    static Image clickableThumbnail(String imageUrl, String alt, String height) {
        return clickableThumbnail(imageUrl, alt, height, "8px");
    }

    static Image clickableThumbnail(String imageUrl, String alt, String height, String borderRadius) {
        Image image = new Image(imageUrl, alt);
        image.setHeight(height);
        image.setWidth(height);
        image.getStyle()
                .set("border-radius", borderRadius)
                .set("object-fit", "cover")
                .set("cursor", "pointer")
                .set("display", "block");
        image.getElement().setAttribute("title", "Klik untuk memperbesar");
        image.addClickListener(event -> open(imageUrl, alt));
        return image;
    }
}
