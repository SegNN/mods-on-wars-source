package dev.fieldlens;

public enum CameraProfile {
    FIELDTAPE("fieldtape", "Bodycam", 0.035, 18.0, 0.3, 0.48, 0.014, 9.0E-4),
    TRAILCAM("trailcam", "TrailCam HeadCam", 0.0, 16.0, 0.16, 0.16, 0.006, 3.0E-4);

    public final String id;
    public final String title;
    public final double drop;
    public final double fovBonus;
    public final double distortion;
    public final double vignette;
    public final double grain;
    public final double chromatic;

    private CameraProfile(String id, String title, double drop, double fovBonus, double distortion, double vignette, double grain, double chromatic) {
        this.id = id;
        this.title = title;
        this.drop = drop;
        this.fovBonus = fovBonus;
        this.distortion = distortion;
        this.vignette = vignette;
        this.grain = grain;
        this.chromatic = chromatic;
    }
}
