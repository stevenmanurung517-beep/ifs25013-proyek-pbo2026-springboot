package org.delcom.ifs25013springbootdeliverycost.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.contextmenu.ContextMenu;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.AfterNavigationEvent;
import com.vaadin.flow.router.AfterNavigationObserver;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.User;
import org.delcom.ifs25013springbootdeliverycost.domain.repository.IUserRepository;
import org.delcom.ifs25013springbootdeliverycost.framework.auth.AuthSession;

import java.util.ArrayList;
import java.util.List;

/**
 * Layout utama untuk halaman yang memerlukan login: drawer navy bertema pengiriman + header putih.
 */
public class MainLayout extends AppLayout implements BeforeEnterObserver, AfterNavigationObserver {

    private final IUserRepository userRepository;
    private final List<NavEntry> navEntries = new ArrayList<>();
    private final Div headerAvatar = new Div();

    private record NavEntry(RouterLink link, String pathPrefix) {
    }

    public MainLayout(IUserRepository userRepository) {
        this.userRepository = userRepository;
        setPrimarySection(Section.DRAWER);
        AuthSession.currentUser(userRepository);
        createHeader();
        createDrawer();
    }

    // ------------------------------------------------------------------
    // Header
    // ------------------------------------------------------------------

    private void createHeader() {
        DrawerToggle toggle = new DrawerToggle();
        toggle.getElement().setAttribute("aria-label", "Buka atau tutup menu navigasi");

        Image logo = new Image("icons/icon.png", "");
        logo.getElement().setAttribute("aria-hidden", "true");
        Span name = new Span("DeliveryCost");
        Div brand = new Div(logo, name);
        brand.addClassName("dc-header-brand");

        configureHeaderAvatar();
        refreshHeaderAvatar(AuthSession.currentUser().orElse(null));

        Div header = new Div(toggle, brand);
        AuthSession.currentUser().ifPresent(user -> header.add(headerUserInfo(user)));
        header.add(headerAvatar);
        header.addClassName("dc-header");
        addToNavbar(header);
    }

    private Div headerUserInfo(User user) {
        Span name = new Span(user.getFullName() == null || user.getFullName().isBlank()
                ? user.getUsername() : user.getFullName());
        name.addClassName("dc-header-user-name");
        Span role = new Span(user.isAdmin() ? "ADMIN" : "PENGGUNA");
        role.addClassName("dc-header-user-role");
        Div info = new Div(name, role);
        info.addClassName("dc-header-user");
        return info;
    }

    private void configureHeaderAvatar() {
        headerAvatar.addClassName("dc-avatar");
        headerAvatar.getElement().setAttribute("title", "Menu akun");
        headerAvatar.getElement().setAttribute("role", "button");
        headerAvatar.getElement().setAttribute("aria-label", "Menu akun");
        headerAvatar.getElement().setAttribute("tabindex", "0");

        ContextMenu accountMenu = new ContextMenu(headerAvatar);
        accountMenu.setOpenOnClick(true);

        AuthSession.currentUser().ifPresent(user -> {
            var identityItem = accountMenu.addItem(accountIdentity(user));
            identityItem.setEnabled(false);
            accountMenu.addItem(menuItemContent(VaadinIcon.USER, "Profil", "#475569", "#0F172A"), event ->
                    UI.getCurrent().navigate(ProfileView.class));
            accountMenu.addItem(menuItemContent(VaadinIcon.SIGN_OUT, "Keluar", "#B91C1C", "#B91C1C"), event -> {
                AuthSession.logout();
                // Full reload agar UI tidak blank setelah keluar dari MainLayout.
                UI.getCurrent().getPage().setLocation("login");
            });
        });
    }

    private VerticalLayout accountIdentity(User user) {
        Span username = new Span(user.getUsername());
        username.getStyle()
                .set("display", "block")
                .set("font-weight", "700")
                .set("font-size", "0.95rem")
                .set("color", "#0F172A")
                .set("margin", "0");

        Span role = new Span(user.isAdmin() ? "ADMIN" : "PENGGUNA");
        role.getStyle()
                .set("display", "block")
                .set("margin-top", "0.15rem")
                .set("font-size", "0.75rem")
                .set("font-weight", "700")
                .set("letter-spacing", "0.04em")
                .set("color", "#1E3A8A");

        VerticalLayout identity = new VerticalLayout(username, role);
        identity.setPadding(false);
        identity.setSpacing(false);
        identity.setMargin(false);
        identity.getStyle()
                .set("gap", "0")
                .set("padding", "0.15rem 0")
                .set("min-width", "8rem");
        return identity;
    }

    private HorizontalLayout menuItemContent(VaadinIcon iconType, String label, String iconColor, String textColor) {
        Icon icon = iconType.create();
        icon.setSize("1rem");
        icon.getStyle()
                .set("color", iconColor)
                .set("flex-shrink", "0")
                .set("margin", "0");

        Span text = new Span(label);
        text.getStyle()
                .set("color", textColor)
                .set("font-weight", "600")
                .set("margin", "0");

        HorizontalLayout content = new HorizontalLayout(icon, text);
        content.setAlignItems(FlexComponent.Alignment.CENTER);
        content.setJustifyContentMode(FlexComponent.JustifyContentMode.START);
        content.setSpacing(false);
        content.setPadding(false);
        content.setMargin(false);
        content.setWidth(null);
        content.getStyle()
                .set("gap", "0.5rem")
                .set("margin", "0")
                .set("padding", "0")
                .set("justify-content", "flex-start")
                .set("display", "inline-flex");
        return content;
    }

    private void refreshHeaderAvatar(User user) {
        headerAvatar.removeAll();
        if (user == null) {
            headerAvatar.setText("?");
            return;
        }
        if (user.getPhotoPath() != null && !user.getPhotoPath().isBlank()) {
            Image image = new Image("/uploads/" + user.getPhotoPath() + "?t=" + System.currentTimeMillis(),
                    "Foto profil " + user.getFullName());
            headerAvatar.add(image);
        } else {
            headerAvatar.setText(UiKit.avatarInitial(user.getFullName(), user.getUsername()));
        }
    }

    // ------------------------------------------------------------------
    // Drawer
    // ------------------------------------------------------------------

    private void createDrawer() {
        Image logo = new Image("icons/icon.png", "");
        logo.getElement().setAttribute("aria-hidden", "true");
        Span brandName = new Span("DeliveryCost");
        brandName.addClassName("dc-brand-name");
        Span brandTag = new Span("Kalkulator Biaya Pengiriman");
        brandTag.addClassName("dc-brand-tag");
        Div brandText = new Div(brandName, brandTag);
        Div brand = new Div(logo, brandText);
        brand.addClassName("dc-nav-brand");

        Div nav = new Div();
        nav.addClassName("dc-nav");
        nav.getElement().setAttribute("role", "navigation");
        nav.getElement().setAttribute("aria-label", "Menu utama");

        Span section = new Span("Menu");
        section.addClassName("dc-nav-section");
        nav.add(section);
        nav.add(navItem("Estimasi Saya", DashboardView.class, "", VaadinIcon.CALC));
        nav.add(navItem("Katalog Layanan", ServicesView.class, "services", VaadinIcon.TRUCK));
        nav.add(navItem("Profil", ProfileView.class, "profile", VaadinIcon.USER));

        AuthSession.currentUser()
                .filter(User::isAdmin)
                .ifPresent(user -> {
                    Span adminSection = new Span("Admin");
                    adminSection.addClassName("dc-nav-section");
                    nav.add(adminSection);
                    nav.add(navItem("Daftar Pengguna", UsersView.class, "users", VaadinIcon.USERS));
                });

        Span formulaTitle = new Span("Rumus biaya");
        formulaTitle.addClassName("dc-formula-title");
        Div formulaBox = new Div(formulaTitle,
                new Span("Tarif dasar + (berat tagih x tarif per kg) + asuransi + biaya tambahan."));
        formulaBox.addClassName("dc-formula");
        Div footer = new Div(formulaBox);
        footer.addClassName("dc-nav-footer");

        VerticalLayout drawer = new VerticalLayout(brand, nav, footer);
        drawer.setSizeFull();
        drawer.setPadding(false);
        drawer.setSpacing(false);
        drawer.expand(nav);
        addToDrawer(drawer);
    }

    private RouterLink navItem(
            String label,
            Class<? extends Component> view,
            String pathPrefix,
            VaadinIcon iconType
    ) {
        Icon icon = iconType.create();
        icon.getElement().setAttribute("aria-hidden", "true");
        Span text = new Span(label);

        RouterLink link = new RouterLink();
        link.setRoute(view);
        link.add(icon, text);
        link.addClassName("dc-nav-item");

        navEntries.add(new NavEntry(link, pathPrefix));
        return link;
    }

    private void highlightActive(String path) {
        String normalized = path == null ? "" : path;
        if (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }

        for (NavEntry entry : navEntries) {
            boolean active;
            if (entry.pathPrefix().isEmpty()) {
                active = normalized.isEmpty();
            } else {
                active = normalized.equals(entry.pathPrefix())
                        || normalized.startsWith(entry.pathPrefix() + "/");
            }
            // Daftar Pengguna tetap aktif saat admin melihat estimasi pengguna lain.
            if ("users".equals(entry.pathPrefix()) && normalized.startsWith("user-estimates")) {
                active = true;
            }
            entry.link().getElement().setAttribute("data-active", String.valueOf(active));
            if (active) {
                entry.link().getElement().setAttribute("aria-current", "page");
            } else {
                entry.link().getElement().removeAttribute("aria-current");
            }
        }
    }

    @Override
    public void afterNavigation(AfterNavigationEvent event) {
        highlightActive(event.getLocation().getPath());
        refreshHeaderAvatar(AuthSession.currentUser(userRepository).orElse(null));
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (AuthSession.currentUser(userRepository).isEmpty()) {
            event.forwardTo(LoginView.class);
        }
    }
}
