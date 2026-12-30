package ivf.aircraft.airframe;

public record Material(String name, double density, double young, double shear, double strength) {
   public static final Material D16T = new Material("Д16Т", 2780.0, 7.2E10, 2.7E10, 4.2E8);
   public static final Material V95T1 = new Material("В95Т1", 2850.0, 7.2E10, 2.7E10, 5.4E8);
   public static final Material STEEL_30KHGSA = new Material("30ХГСА", 7850.0, 2.1E11, 8.0E10, 1.08E9);
   public static final Material ABVT20 = new Material("АБВТ-20", 4450.0, 1.15E11, 4.3E10, 9.5E8);
   public static final double COVER_STRESS = 3.8E8;
   public static final double WEB_SHEAR = 2.3E8;
}
