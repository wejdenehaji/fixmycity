package tn.fixmycity.incident.common;

import java.util.List;

public final class Governorates {
    private Governorates() {}
    public record Gov(String name, double latitude, double longitude) {}

    public static final List<Gov> ALL = List.of(
        new Gov("Ariana", 36.86, 10.19), new Gov("Béja", 36.73, 9.18), new Gov("Ben Arous", 36.75, 10.22),
        new Gov("Bizerte", 37.27, 9.87), new Gov("Gabès", 33.88, 10.10), new Gov("Gafsa", 34.43, 8.78),
        new Gov("Jendouba", 36.50, 8.78), new Gov("Kairouan", 35.68, 10.10), new Gov("Kasserine", 35.17, 8.83),
        new Gov("Kébili", 33.70, 8.97), new Gov("Le Kef", 36.17, 8.71), new Gov("Mahdia", 35.50, 11.06),
        new Gov("La Manouba", 36.81, 10.10), new Gov("Médenine", 33.35, 10.50), new Gov("Monastir", 35.78, 10.83),
        new Gov("Nabeul", 36.45, 10.74), new Gov("Sfax", 34.74, 10.76), new Gov("Sidi Bouzid", 35.04, 9.49),
        new Gov("Siliana", 36.09, 9.37), new Gov("Sousse", 35.83, 10.64), new Gov("Tataouine", 32.93, 10.45),
        new Gov("Tozeur", 33.92, 8.13), new Gov("Tunis", 36.81, 10.18), new Gov("Zaghouan", 36.40, 10.14));

    public static Gov find(String name) {
        if (name == null) return null;
        String n = name.trim();
        return ALL.stream().filter(g -> g.name().equalsIgnoreCase(n)).findFirst().orElse(null);
    }
    public static boolean isValid(String name) { return find(name) != null; }
}
