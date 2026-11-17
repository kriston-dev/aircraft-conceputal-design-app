package com.kriston.test1;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

public class DatcomWrapper {
    public static class Parameters {
        public double mach = 0.2;
        public double altitudeM = 0;
        public double alphaStartDeg = -4;
        public double alphaStepDeg = 2;
        public double alphaCount = 9;
        public double wingAreaM2;
        public double wingSpanM;
        public double macM;
        public double wingRootChordM;
        public double wingTipChordM;
        public double wingSweepDeg;
        public double xCgM;
        public double xWingM;
        public double xHorizontalTailM;
        public double xVerticalTailM;
        public double horizontalRootChordM;
        public double horizontalTipChordM;
        public double horizontalSpanM;
        public double verticalRootChordM;
        public double verticalTipChordM;
        public double verticalSpanM;
        public double horizontalSweepDeg;
        public double verticalSweepDeg;
    }

    public record Result(Path runDirectory, String inputFile, String outputFile, String processLog) {
    }

    private static final double FT_PER_M = 3.280839895;

    private static String n(double x) {
        return String.format(Locale.US, "%.8f", x);
    }

    private static String ft(double metres) {
        return n(metres * FT_PER_M);
    }

    private static String sqFt(double squareMetres) {
        return n(squareMetres * FT_PER_M * FT_PER_M);
    }

    private static String naca(String prefix, String airfoil4) {
        if (airfoil4 == null || !Pattern.matches("[0-9]{4}", airfoil4))
            throw new IllegalArgumentException("NACA airfoils must have exactly four digits, such as 2412 or 0012.");
        return "NACA-" + prefix + "-4-" + airfoil4;
    }

    public String createInput(Parameters p, String wingAirfoil4, String horizontalAirfoil4, String verticalAirfoil4) {
        double[] positive = { p.mach, p.wingAreaM2, p.wingSpanM, p.macM,
                p.wingRootChordM, p.wingTipChordM, p.horizontalRootChordM, p.horizontalTipChordM,
                p.horizontalSpanM, p.verticalRootChordM, p.verticalTipChordM, p.verticalSpanM };
        for (double x : positive)
            if (!Double.isFinite(x) || x <= 0)
                throw new IllegalArgumentException(
                        "Mach, wing geometry, and tail chord/span dimensions must be positive.");
        if (p.mach >= 1 || p.mach < 0.01)
            throw new IllegalArgumentException("This initial DATCOM form supports subsonic Mach 0.01–0.99.");
        if (p.alphaCount < 2 || p.alphaCount > 20 || p.alphaCount != Math.floor(p.alphaCount))
            throw new IllegalArgumentException("Number of angles of attack must be an integer from 2 through 20.");
        if (p.alphaStepDeg <= 0 || !Double.isFinite(p.alphaStepDeg))
            throw new IllegalArgumentException("AoA step must be positive.");
        StringBuilder deck = new StringBuilder("CASEID AIRCRAFT CONCEPTUAL DESIGNER\n");
        deck.append("$FLTCON NMACH=1.0,MACH(1)=").append(n(p.mach))
                .append(",NALT=1.0,ALT(1)=").append(ft(p.altitudeM))
                .append(",NALPHA=").append((int) p.alphaCount).append(",\n");
        for (int i = 0; i < (int) p.alphaCount; i += 4) {
            deck.append(" ALSCHD(").append(i + 1).append(")=");
            for (int j = i; j < Math.min(i + 4, (int) p.alphaCount); j++) {
                deck.append(n(p.alphaStartDeg + j * p.alphaStepDeg)).append(',');
            }
            deck.append(i + 4 >= (int) p.alphaCount ? "$\n" : "\n");
        }
        deck.append("$OPTINS SREF=").append(sqFt(p.wingAreaM2))
                .append(",CBARR=").append(ft(p.macM))
                .append(",BLREF=").append(ft(p.wingSpanM)).append(",$\n");
        deck.append("$SYNTHS XCG=").append(ft(p.xCgM)).append(",ZCG=0.0,")
                .append("XW=").append(ft(p.xWingM)).append(",ZW=0.0,ALIW=0.0,\n")
                .append(" XH=").append(ft(p.xHorizontalTailM)).append(",ZH=0.0,ALIH=0.0,")
                .append("XV=").append(ft(p.xVerticalTailM)).append(",\n")
                .append(" ZV=0.0,VERTUP=.TRUE.,$\n");
        deck.append("$WGPLNF CHRDR=").append(ft(p.wingRootChordM))
                .append(",CHRDTP=").append(ft(p.wingTipChordM)).append(",\n")
                .append(" SSPN=").append(ft(p.wingSpanM / 2))
                .append(",SSPNE=").append(ft(p.wingSpanM / 2)).append(",\n")
                .append(" SAVSI=").append(n(p.wingSweepDeg))
                .append(",CHSTAT=0.25,TWISTA=0.0,SSPNDD=0.0,\n")
                .append(" DHDADI=0.0,DHDADO=0.0,TYPE=1.0,$\n")
                .append(naca("W", wingAirfoil4)).append('\n');
        deck.append("$HTPLNF CHRDR=").append(ft(p.horizontalRootChordM))
                .append(",CHRDTP=").append(ft(p.horizontalTipChordM)).append(",\n")
                .append(" SSPN=").append(ft(p.horizontalSpanM / 2))
                .append(",SSPNE=").append(ft(p.horizontalSpanM / 2)).append(",\n")
                .append(" SAVSI=").append(n(p.horizontalSweepDeg))
                .append(",CHSTAT=0.25,TWISTA=0.0,TYPE=1.0,$\n")
                .append(naca("H", horizontalAirfoil4)).append('\n');
        deck.append("$VTPLNF CHRDR=").append(ft(p.verticalRootChordM))
                .append(",CHRDTP=").append(ft(p.verticalTipChordM)).append(",\n")
                .append(" SSPN=").append(ft(p.verticalSpanM))
                .append(",SSPNE=").append(ft(p.verticalSpanM)).append(",\n")
                .append(" SAVSI=").append(n(p.verticalSweepDeg))
                .append(",CHSTAT=0.25,TWISTA=0.0,TYPE=1.0,$\n")
                .append(naca("V", verticalAirfoil4)).append('\n')
                .append("DIM FT\nDERIV DEG\nDAMP\nNEXT CASE\n");
        return deck.toString();
    }

    public Result runDatcom(Path executable, Parameters p, String wingAirfoil4, String horizontalAirfoil4,
            String verticalAirfoil4) throws IOException, InterruptedException {
        if (executable == null || !Files.isRegularFile(executable))
            throw new IllegalArgumentException("Choose an existing Digital DATCOM executable.");
        String deck = createInput(p, wingAirfoil4, horizontalAirfoil4, verticalAirfoil4);
        Path folder = Path.of(System.getProperty("user.home"), ".aircraft-designer", "datcom-runs",
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS")));
        Files.createDirectories(folder);
        Path input = folder.resolve("datcom.in");
        Files.writeString(input, deck, StandardCharsets.US_ASCII);
        ProcessBuilder builder = new ProcessBuilder(executable.toAbsolutePath().toString());
        builder.directory(folder.toFile());
        builder.redirectErrorStream(true);
        builder.redirectOutput(folder.resolve("datcom-process.log").toFile());
        Process process = builder.start();
        if (!process.waitFor(60, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            throw new IOException("DATCOM did not finish within 60 seconds. See " + folder);
        }
        String processLog = Files.readString(folder.resolve("datcom-process.log"));
        Path output = folder.resolve("datcom.out");
        if (!Files.isRegularFile(output) || Files.size(output) == 0) {
            throw new IOException(
                    "DATCOM did not produce the datcom.out :( (exit=" + process.exitValue() + "). Folder: " +
                            folder + "\n" + processLog);
        }
        String result = Files.readString(output, StandardCharsets.ISO_8859_1);
        return new Result(folder, deck, result, processLog);
    }
}
