package dev.fieldlens.weapon;

import java.util.ArrayList;
import java.util.List;
import java.util.ListIterator;

public final class DecalGeometry {
    private DecalGeometry() {
    }

    public static List<DecalGeometry.Point> halfPlane(List<DecalGeometry.Point> input, double a, double b, double c) {
        if (input.isEmpty()) {
            return input;
        } else {
            boolean inside = false;
            boolean outside = false;

            for (DecalGeometry.Point point : input) {
                if (a * point.x + b * point.y <= c) {
                    inside = true;
                } else {
                    outside = true;
                }

                if (inside && outside) {
                    break;
                }
            }

            if (!outside) {
                return input;
            } else if (!inside) {
                return List.of();
            } else {
                ArrayList<DecalGeometry.Point> out = new ArrayList<>(input.size() + 1);
                DecalGeometry.Point old = input.get(input.size() - 1);
                double d0 = a * old.x + b * old.y - c;

                for (DecalGeometry.Point next : input) {
                    double d1 = a * next.x + b * next.y - c;
                    if (d0 <= 0.0 != d1 <= 0.0) {
                        double t = d0 / (d0 - d1);
                        out.add(new DecalGeometry.Point(old.x + (next.x - old.x) * t, old.y + (next.y - old.y) * t));
                    }

                    if (d1 <= 0.0) {
                        out.add(next);
                    }

                    old = next;
                    d0 = d1;
                }

                return out;
            }
        }
    }

    public static List<DecalGeometry.Point> clip(List<DecalGeometry.Point> input, DecalGeometry.Rect r) {
        return halfPlane(halfPlane(halfPlane(halfPlane(input, -1.0, 0.0, -r.left), 1.0, 0.0, r.right), 0.0, -1.0, -r.bottom), 0.0, 1.0, r.top);
    }

    public static List<DecalGeometry.Point> cell(List<DecalGeometry.Point> input, DecalGeometry.Site owner, List<DecalGeometry.Site> neighbours) {
        for (DecalGeometry.Site other : neighbours) {
            if (other.id != owner.id) {
                double dx = other.x - owner.x;
                double dy = other.y - owner.y;
                if (dx * dx + dy * dy < 1.0E-14) {
                    if (other.radius > owner.radius || other.radius == owner.radius && other.id < owner.id) {
                        return List.of();
                    }
                } else {
                    double c = (dx * dx + dy * dy + owner.radius * owner.radius - other.radius * other.radius) * 0.5 + dx * owner.x + dy * owner.y;
                    input = halfPlane(input, dx, dy, c);
                    if (!input.isEmpty()) {
                        continue;
                    }
                    break;
                }
            }
        }

        return input;
    }

    public static List<DecalGeometry.Point> convexClip(List<DecalGeometry.Point> input, List<DecalGeometry.Point> boundary) {
        return new DecalGeometry.ConvexBoundary(boundary).clip(input);
    }

    public static List<List<DecalGeometry.Point>> limitedCells(List<DecalGeometry.Point> input, DecalGeometry.Site owner, List<DecalGeometry.Bid> neighbours) {
        if (input.size() < 3) {
            return List.of();
        } else {
            double left = Double.POSITIVE_INFINITY;
            double bottom = left;
            double right = Double.NEGATIVE_INFINITY;
            double top = right;

            for (DecalGeometry.Point p : input) {
                left = Math.min(left, p.x);
                bottom = Math.min(bottom, p.y);
                right = Math.max(right, p.x);
                top = Math.max(top, p.y);
            }

            ArrayList<List<DecalGeometry.Point>> cells = new ArrayList<>();
            cells.add(input);

            for (DecalGeometry.Bid bid : neighbours) {
                DecalGeometry.Site other = bid.site;
                if (other.id != owner.id) {
                    double dx = other.x - owner.x;
                    double dy = other.y - owner.y;
                    DecalGeometry.Rect r = bid.coverage;
                    if (r.valid() && !(r.right <= left) && !(r.left >= right) && !(r.top <= bottom) && !(r.bottom >= top)) {
                        boolean fullCover = r.left <= left && r.right >= right && r.bottom <= bottom && r.top >= top;
                        if (fullCover) {
                            if (dx * dx + dy * dy < 1.0E-14) {
                                if (other.radius > owner.radius || other.radius == owner.radius && other.id < owner.id) {
                                    return List.of();
                                }
                            } else {
                                double c = (dx * dx + dy * dy + owner.radius * owner.radius - other.radius * other.radius) * 0.5 + dx * owner.x + dy * owner.y;
                                ListIterator<List<DecalGeometry.Point>> iterator = cells.listIterator();

                                while (iterator.hasNext()) {
                                    List<DecalGeometry.Point> clipped = halfPlane(iterator.next(), dx, dy, c);
                                    if (area(clipped) <= 1.0E-13) {
                                        iterator.remove();
                                    } else {
                                        iterator.set(clipped);
                                    }
                                }

                                if (cells.isEmpty()) {
                                    break;
                                }
                            }
                        } else {
                            List<DecalGeometry.Point> cut = List.of(
                                new DecalGeometry.Point(r.left, r.bottom),
                                new DecalGeometry.Point(r.right, r.bottom),
                                new DecalGeometry.Point(r.right, r.top),
                                new DecalGeometry.Point(r.left, r.top)
                            );
                            if (dx * dx + dy * dy < 1.0E-14) {
                                if (other.radius < owner.radius || other.radius == owner.radius && other.id > owner.id) {
                                    continue;
                                }
                            } else {
                                double c = (dx * dx + dy * dy + owner.radius * owner.radius - other.radius * other.radius) * 0.5 + dx * owner.x + dy * owner.y;
                                cut = halfPlane(cut, -dx, -dy, -c);
                            }

                            if (!(area(cut) < 1.0E-13)) {
                                DecalGeometry.ConvexBoundary boundary = new DecalGeometry.ConvexBoundary(cut);
                                ArrayList<List<DecalGeometry.Point>> next = new ArrayList<>();

                                for (List<DecalGeometry.Point> cell : cells) {
                                    if (area(boundary.clip(cell)) <= 1.0E-13) {
                                        next.add(cell);
                                    } else {
                                        next.addAll(subtractConvex(cell, cut));
                                    }
                                }

                                cells = next;
                                if (next.isEmpty()) {
                                    break;
                                }
                            }
                        }
                    }
                }
            }

            return cells;
        }
    }

    private static List<List<DecalGeometry.Point>> subtractConvex(List<DecalGeometry.Point> input, List<DecalGeometry.Point> cut) {
        ArrayList<List<DecalGeometry.Point>> out = new ArrayList<>();
        List<DecalGeometry.Point> remaining = input;

        for (int i = 0; i < cut.size() && !remaining.isEmpty(); i++) {
            DecalGeometry.Point a = cut.get(i);
            DecalGeometry.Point b = cut.get((i + 1) % cut.size());
            double nx = b.y - a.y;
            double ny = a.x - b.x;
            double c = nx * a.x + ny * a.y;
            List<DecalGeometry.Point> outside = halfPlane(remaining, -nx, -ny, -c);
            if (area(outside) > 1.0E-13) {
                out.add(outside);
            }

            remaining = halfPlane(remaining, nx, ny, c);
        }

        return out;
    }

    public static double area(List<DecalGeometry.Point> polygon) {
        if (polygon.size() < 3) {
            return 0.0;
        } else {
            double a = 0.0;
            double x = polygon.get(0).x;
            double y = polygon.get(0).y;

            for (int i = 0; i < polygon.size(); i++) {
                DecalGeometry.Point p = polygon.get(i);
                DecalGeometry.Point q = polygon.get((i + 1) % polygon.size());
                a += (p.x - x) * (q.y - y) - (p.y - y) * (q.x - x);
            }

            return Math.abs(a) * 0.5;
        }
    }

    public static List<DecalGeometry.Rect> subtract(DecalGeometry.Rect r, DecalGeometry.Rect cut) {
        double l = Math.max(r.left, cut.left);
        double b = Math.max(r.bottom, cut.bottom);
        double h = Math.min(r.right, cut.right);
        double t = Math.min(r.top, cut.top);
        if (!(l >= h) && !(b >= t)) {
            ArrayList<DecalGeometry.Rect> out = new ArrayList<>();

            for (DecalGeometry.Rect part : List.of(
                new DecalGeometry.Rect(r.left, r.bottom, l, r.top),
                new DecalGeometry.Rect(h, r.bottom, r.right, r.top),
                new DecalGeometry.Rect(l, r.bottom, h, b),
                new DecalGeometry.Rect(l, t, h, r.top)
            )) {
                if (part.valid()) {
                    out.add(part);
                }
            }

            return out;
        } else {
            return List.of(r);
        }
    }

    public static double smooth(double a, double b, double x) {
        double t = Math.max(0.0, Math.min(1.0, (x - a) / (b - a)));
        return t * t * (3.0 - 2.0 * t);
    }

    public record Bid(DecalGeometry.Site site, DecalGeometry.Rect coverage) {
    }

    static final class ConvexBoundary {
        private final DecalGeometry.Plane[] planes;

        ConvexBoundary(List<DecalGeometry.Point> boundary) {
            this.planes = new DecalGeometry.Plane[boundary.size() < 3 ? 0 : boundary.size()];
            if (this.planes.length != 0) {
                double signed = 0.0;
                double x = boundary.get(0).x;
                double y = boundary.get(0).y;

                for (int i = 0; i < this.planes.length; i++) {
                    DecalGeometry.Point a = boundary.get(i);
                    DecalGeometry.Point b = boundary.get((i + 1) % this.planes.length);
                    signed += (a.x - x) * (b.y - y) - (a.y - y) * (b.x - x);
                }

                double sign = signed >= 0.0 ? 1.0 : -1.0;

                for (int i = 0; i < this.planes.length; i++) {
                    DecalGeometry.Point a = boundary.get(i);
                    DecalGeometry.Point b = boundary.get((i + 1) % this.planes.length);
                    double nx = (b.y - a.y) * sign;
                    double ny = (a.x - b.x) * sign;
                    this.planes[i] = new DecalGeometry.Plane(nx, ny, nx * a.x + ny * a.y);
                }
            }
        }

        List<DecalGeometry.Point> clip(List<DecalGeometry.Point> input) {
            if (this.planes.length == 0) {
                return List.of();
            } else {
                for (DecalGeometry.Plane plane : this.planes) {
                    input = DecalGeometry.halfPlane(input, plane.x, plane.y, plane.distance);
                    if (input.isEmpty()) {
                        break;
                    }
                }

                return input;
            }
        }
    }

    private record Plane(double x, double y, double distance) {
    }

    public record Point(double x, double y) {
    }

    public record Rect(double left, double bottom, double right, double top) {
        public boolean valid() {
            return this.right - this.left > 1.0E-6 && this.top - this.bottom > 1.0E-6;
        }
    }

    public record Site(double x, double y, double radius, long id) {
    }
}
