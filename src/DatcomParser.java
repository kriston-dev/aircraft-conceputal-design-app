package com.kriston.test1;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DatcomParser {
    public record Coefficients(double alphaDeg, double cd, double cl, double cm,
                               double claPerDegree, double cmaPerDegree, double downwashDeg) { }
    private static double parseNumber(String text) {
        double value = Double.parseDouble(text.replace('D','E').replace('d','E'));
        return Math.abs(value) >= 99999 ? Double.NaN : value;
    }
    public static List<Coefficients> parse(String output) {
        List<Coefficients> results = new ArrayList<>();
        List<double[]> downwash = new ArrayList<>();
        boolean mainTable = false, downwashTable = false;
        for (String line : output.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.matches("0?\\s*ALPHA\\s+CD\\s+CL\\s+CM.*")) {
                mainTable = true;
                downwashTable = false;
                continue;
            }
            if (trimmed.contains("ALPHA") && trimmed.contains("EPSLON") && trimmed.contains("Q/QINF")) {
                mainTable = false;
                downwashTable = true;
                continue;
            }
            if (!trimmed.matches("[+-]?\\d.*")) {
                if (!trimmed.isEmpty()) { mainTable = false; downwashTable = false; }
                continue;
            }
            String[] parts = trimmed.split("\\s+");
            if (mainTable && parts.length >= 4) {
                try {
                    double angle = parseNumber(parts[0]);
                    double cd = parseNumber(parts[1]);
                    double cl = parseNumber(parts[2]);
                    double cm = parseNumber(parts[3]);
                    double cla = parts.length > 7 ? parseNumber(parts[7]) : Double.NaN;
                    double cma = parts.length > 8 ? parseNumber(parts[8]) : Double.NaN;
                    if (Math.abs(angle) <= 90 && results.stream().noneMatch(row -> row.alphaDeg() == angle))
                        results.add(new Coefficients(angle,cd,cl,cm,cla,cma,Double.NaN));
                } catch (NumberFormatException ignored) { }
            } else if (downwashTable && parts.length >= 3) {
                try { downwash.add(new double[] { parseNumber(parts[0]), parseNumber(parts[2]) }); }
                catch (NumberFormatException ignored) { }
            }
        }
        List<Coefficients> merged = new ArrayList<>();
        for (Coefficients row : results) {
            double epsilon = Double.NaN;
            for (double[] eps : downwash)
                if (Math.abs(eps[0] - row.alphaDeg()) < 1e-6) { epsilon = eps[1]; break; }
            merged.add(new Coefficients(row.alphaDeg(),row.cd(),row.cl(),row.cm(),
                    row.claPerDegree(),row.cmaPerDegree(),epsilon));
        }
        return merged;
    }

    public static Coefficients exactAoA(List<Coefficients> rows, double alphaDeg) {
        return rows.stream().filter(r -> Math.abs(r.alphaDeg() - alphaDeg) < 1e-6)
                .findFirst().orElseThrow(() -> new IllegalArgumentException(
                        "No DATCOM output for AoA " + alphaDeg + "°. Include this exact angle in the flight conditions."));
    }

    public static String summary(List<Coefficients> rows) {
        StringBuilder out = new StringBuilder("\n\nParsed DATCOM coefficients (per degree):\n");
        out.append("AoA       CD       CL       CM       CLA       CMA      EPSLON\n");
        for (Coefficients r : rows) out.append(String.format(Locale.US,
                "%5.1f  %8.4f %8.4f %8.4f  %8.5f  %8.5f  %8.3f%n",
                r.alphaDeg(),r.cd(),r.cl(),r.cm(),r.claPerDegree(),r.cmaPerDegree(),r.downwashDeg()));
        return out.toString();
    }
}
