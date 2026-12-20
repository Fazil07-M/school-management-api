package az.iktex.organization.structure.testders.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.LocaleResolver;

import java.util.Locale;

public class LanguageLocaleResolver implements LocaleResolver {

    private static final Locale DEFAULT_LOCALE = Locale.of("az");

    @Override
    public Locale resolveLocale(HttpServletRequest request) {
        String lang = request.getParameter("lang");
        if (lang == null || lang.isBlank()) {
            lang = request.getHeader("Accept-Language");
        }
        if (lang == null || lang.isBlank()) {
            return DEFAULT_LOCALE;
        }
        String normalized = lang.trim().toLowerCase().split("[,;-]")[0];
        return switch (normalized) {
            case "en", "eng" -> Locale.ENGLISH;
            case "ru", "rus" -> Locale.of("ru");
            case "az", "aze" -> DEFAULT_LOCALE;
            default -> DEFAULT_LOCALE;
        };
    }

    @Override
    public void setLocale(HttpServletRequest request, HttpServletResponse response, Locale locale) {
    // Stateless header/query dil seçimi üçün lazım deyil
    }
}