package org.delcom.ifs25013springbootdeliverycost.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25013springbootdeliverycost.adapter.presenter.ShippingPresenter;
import org.delcom.ifs25013springbootdeliverycost.adapter.storage.FileStorage;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.User;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.DomainException;
import org.delcom.ifs25013springbootdeliverycost.framework.auth.AuthSession;
import org.delcom.ifs25013springbootdeliverycost.usecase.AuthUseCase;
import org.delcom.ifs25013springbootdeliverycost.usecase.ShipmentUseCase;
import org.delcom.ifs25013springbootdeliverycost.usecase.UserUseCase;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Profil pengguna: ringkasan akun di kiri, formulir foto dan informasi akun di kanan.
 */
@Route(value = "profile", layout = MainLayout.class)
@PageTitle("Profil - DeliveryCost")
public class ProfileView extends Div {

    private static final String[] METER_TEXT = {"", "Lemah", "Cukup", "Kuat", "Sangat kuat"};

    private final UserUseCase userUseCase;
    private final FileStorage fileStorage;
    private final Image photoPreview = new Image();
    private final Span photoInitial = new Span();
    private final Div photoFrame = new Div();
    private final Span photoPlaceholder = new Span("Belum ada foto profil. Upload foto di bawah.");
    private final Span sideName = new Span();
    private final Span sideUsername = new Span();

    public ProfileView(
            UserUseCase userUseCase,
            FileStorage fileStorage,
            ShipmentUseCase shipmentUseCase,
            ShippingPresenter presenter
    ) {
        this.userUseCase = userUseCase;
        this.fileStorage = fileStorage;

        addClassName("dc-page");
        User user = AuthSession.currentUser().orElseThrow();

        TextField fullName = new TextField("Nama Lengkap");
        fullName.setWidthFull();
        fullName.setValue(user.getFullName());

        TextField username = new TextField("Username");
        username.setWidthFull();
        username.setValue(user.getUsername());
        username.setReadOnly(true);

        PasswordField password = new PasswordField("Password Baru (opsional)");
        password.setHelperText("Kosongkan jika tidak ingin mengganti. Minimal "
                + AuthUseCase.MIN_PASSWORD_LENGTH + " karakter.");
        password.setWidthFull();
        password.setValueChangeMode(ValueChangeMode.EAGER);
        Div meter = buildPasswordMeter(password);

        configurePhotoFrame();
        refreshPhoto(user);

        AtomicReference<String> pendingPhotoName = new AtomicReference<>();
        AtomicReference<byte[]> pendingPhotoData = new AtomicReference<>();
        Upload upload = UiKit.imageUpload(pendingPhotoName, pendingPhotoData);

        ProgressBar loadingBar = new ProgressBar();
        loadingBar.setIndeterminate(true);
        loadingBar.setVisible(false);
        loadingBar.setWidthFull();

        Button savePhoto = new Button("Simpan Foto", VaadinIcon.CHECK.create());
        Button saveProfile = new Button("Simpan Profil", VaadinIcon.CHECK.create());
        saveProfile.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveProfile.getStyle().set("margin-top", "0.5rem");

        savePhoto.addClickListener(event -> {
            loadingBar.setVisible(true);
            savePhoto.setEnabled(false);
            try {
                String filename = pendingPhotoName.get();
                byte[] data = pendingPhotoData.get();
                if (filename == null || filename.isBlank() || data == null) {
                    loadingBar.setVisible(false);
                    savePhoto.setEnabled(true);
                    UiKit.error("Pilih file foto terlebih dahulu");
                    return;
                }
                String path = fileStorage.store("profiles", filename, new ByteArrayInputStream(data));
                User updated = userUseCase.updatePhoto(user.getId(), path);
                AuthSession.refresh(updated);
                refreshPhoto(updated);
                pendingPhotoName.set(null);
                pendingPhotoData.set(null);
                loadingBar.setVisible(false);
                savePhoto.setEnabled(true);
                UiKit.success("Foto profil diperbarui");
                UI.getCurrent().navigate(ProfileView.class);
            } catch (DomainException | IOException ex) {
                loadingBar.setVisible(false);
                savePhoto.setEnabled(true);
                UiKit.error(ex.getMessage());
            }
        });

        saveProfile.addClickListener(event -> {
            loadingBar.setVisible(true);
            saveProfile.setEnabled(false);
            try {
                User updated = userUseCase.updateProfile(user.getId(), fullName.getValue(), password.getValue());
                AuthSession.refresh(updated);
                password.clear();
                sideName.setText(updated.getFullName());
                loadingBar.setVisible(false);
                saveProfile.setEnabled(true);
                UiKit.success("Profil diperbarui");
            } catch (DomainException ex) {
                loadingBar.setVisible(false);
                saveProfile.setEnabled(true);
                UiKit.error(ex.getMessage());
            }
        });

        Div head = UiKit.pageHeader(VaadinIcon.USER.create(), "Profil",
                "Perbarui nama, password, dan foto profilmu.");

        Div photoCard = new Div(cardTitle("Foto Profil", "Format PNG, JPG, atau WEBP."), upload, savePhoto);
        photoCard.addClassName("dc-card");
        photoCard.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "0.65rem");

        Div infoCard = new Div(cardTitle("Informasi Akun", "Username tidak dapat diubah."),
                fullName, username, password, meter, loadingBar, saveProfile);
        infoCard.addClassName("dc-card");
        infoCard.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "0.65rem");

        Div stack = new Div(photoCard, infoCard);
        stack.addClassName("dc-profile-stack");

        Div layout = new Div(buildSideCard(user, shipmentUseCase, presenter), stack);
        layout.addClassName("dc-profile-layout");
        add(head, layout);
    }

    private static Div cardTitle(String title, String subtitle) {
        H2 heading = new H2(title);
        heading.addClassName("dc-card-title");
        Paragraph sub = new Paragraph(subtitle);
        sub.addClassName("dc-card-sub");
        return new Div(heading, sub);
    }

    private Div buildSideCard(User user, ShipmentUseCase shipmentUseCase, ShippingPresenter presenter) {
        sideName.setText(user.getFullName());
        sideName.addClassName("dc-profile-name");
        sideUsername.setText("@" + user.getUsername());
        sideUsername.addClassName("dc-profile-user");

        ShipmentUseCase.Summary summary = shipmentUseCase.summary(user.getId());
        Div facts = new Div(
                profileFact(String.valueOf(summary.count()), "Estimasi tersimpan"),
                profileFact(presenter.formatMoney(summary.totalCost()), "Total biaya"));
        facts.addClassName("dc-profile-facts");

        Div card = new Div(photoFrame, photoPlaceholder, sideName, sideUsername,
                UiKit.badge(user.isAdmin() ? "ADMIN" : "PENGGUNA", user.isAdmin() ? "orange" : "blue"), facts);
        card.addClassNames("dc-card", "dc-profile-side");
        return card;
    }

    private static Div profileFact(String value, String label) {
        Div fact = new Div();
        fact.addClassName("dc-profile-fact");
        fact.getElement().appendChild(new com.vaadin.flow.dom.Element("strong").setText(value));
        fact.add(new Span(label));
        return fact;
    }

    /** Meteter kekuatan password sederhana (panjang, huruf+angka, simbol); tersembunyi saat kolom kosong. */
    private static Div buildPasswordMeter(PasswordField password) {
        Div fill = new Div();
        fill.addClassName("dc-meter-fill");
        Div track = new Div(fill);
        track.addClassName("dc-meter-track");
        Span text = new Span();
        text.addClassName("dc-meter-text");
        Div meter = new Div(track, text);
        meter.addClassName("dc-meter");
        meter.setVisible(false);

        password.addValueChangeListener(event -> {
            int level = passwordLevel(event.getValue());
            meter.setVisible(level > 0);
            fill.getElement().setAttribute("data-level", String.valueOf(level));
            text.setText("Kekuatan password: " + METER_TEXT[level]);
        });
        return meter;
    }

    /** 0 untuk kosong; 1 (lemah) sampai 4 (sangat kuat) untuk isian apa pun. */
    static int passwordLevel(String value) {
        if (value == null || value.isEmpty()) {
            return 0;
        }
        int score = 0;
        if (value.length() >= AuthUseCase.MIN_PASSWORD_LENGTH) {
            score++;
        }
        if (value.length() >= 12) {
            score++;
        }
        if (value.chars().anyMatch(Character::isLetter) && value.chars().anyMatch(Character::isDigit)) {
            score++;
        }
        if (value.chars().anyMatch(c -> !Character.isLetterOrDigit(c))) {
            score++;
        }
        return Math.max(1, score);
    }

    private void configurePhotoFrame() {
        photoPreview.setWidth("132px");
        photoPreview.setHeight("132px");
        photoPreview.getStyle()
                .set("border-radius", "50%")
                .set("object-fit", "cover")
                .set("display", "block")
                .set("cursor", "zoom-in");
        photoPreview.getElement().setAttribute("title", "Klik untuk memperbesar");
        photoPreview.addClickListener(
                event -> ImagePreviewDialog.open(photoPreview.getSrc(), photoPreview.getAlt().orElse("Foto profil")));

        photoInitial.getStyle()
                .set("width", "132px")
                .set("height", "132px")
                .set("border-radius", "50%")
                .set("display", "inline-flex")
                .set("align-items", "center")
                .set("justify-content", "center")
                .set("background", "#DBEAFE")
                .set("color", "#1E3A8A")
                .set("font-weight", "800")
                .set("font-size", "2.8rem");

        photoFrame.getStyle()
                .set("width", "132px")
                .set("height", "132px")
                .set("border-radius", "50%")
                .set("overflow", "hidden")
                .set("border", "4px solid #93C5FD")
                .set("box-shadow", "0 10px 24px rgba(29, 78, 216, 0.25)")
                .set("flex-shrink", "0")
                .set("background", "#EFF6FF");

        photoPlaceholder.addClassName("dc-muted");
    }

    private void refreshPhoto(User user) {
        photoInitial.setText(UiKit.avatarInitial(user.getFullName(), user.getUsername()));

        photoFrame.removeAll();
        if (user.getPhotoPath() == null || user.getPhotoPath().isBlank()) {
            photoFrame.add(photoInitial);
            photoPlaceholder.setVisible(true);
            return;
        }
        photoPreview.setSrc("/uploads/" + user.getPhotoPath() + "?t=" + System.currentTimeMillis());
        photoPreview.setAlt("Foto profil " + user.getFullName());
        photoFrame.add(photoPreview);
        photoPlaceholder.setVisible(false);
    }
}
