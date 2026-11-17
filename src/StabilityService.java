package com.kriston.test1;
public class StabilityService {
    public static stResults calculate_ST(twResults TW, TWAircraftInput tw, STAircraftInput input) {
        if (input.Wing_area <= 0 || tw.Span <= 0 || input.AR_HS <= 0 || input.AR_VS <= 0
                || input.Cockpit_radius + input.Fuselage_radius_near_tail <= 0 || input.TR <= 0)
            throw new IllegalArgumentException("Enter positive wing, span, aspect ratio and fuselage radius values.");
        stResults ST = new stResults();
        ST.root_chord = 2 * input.Wing_area / (tw.Span * (1 + input.TR));
        ST.tip_chord = input.TR * ST.root_chord;
        ST.MAC_ref = (2.0 / 3) * ST.root_chord * (1 + input.TR + input.TR * input.TR) / (1 + input.TR);
        ST.Tail_moment_arm = Math.sqrt((2 * input.Wing_area *
                (input.Horizontal_tail_volume_coeff * ST.MAC_ref + input.Vertical_tail_volume_coeff * tw.Span)) /
                (Math.PI * (input.Cockpit_radius + input.Fuselage_radius_near_tail)));
        ST.HS_Wing_area = input.Horizontal_tail_volume_coeff * input.Wing_area * ST.MAC_ref / ST.Tail_moment_arm;
        ST.VS_Wing_area = input.Vertical_tail_volume_coeff * input.Wing_area * tw.Span / ST.Tail_moment_arm;
        ST.HS_Span = Math.sqrt(input.AR_HS * ST.HS_Wing_area);
        ST.VS_Span = Math.sqrt(input.AR_VS * ST.VS_Wing_area);
        ST.wing_AR_ref = tw.Span * tw.Span / input.Wing_area;
        ST.tail_lift_curve_slope = 2 * Math.PI * input.AR_HS /
                (2 + Math.sqrt(4 + input.AR_HS * input.AR_HS));
        ST.wing_lift_curve_slope = 2 * Math.PI * ST.wing_AR_ref /
                (2 + Math.sqrt(4 + ST.wing_AR_ref * ST.wing_AR_ref));
        ST.Y_MAC = tw.Span / 6 * (1 + 2 * input.TR) / (1 + input.TR);
        ST.X_leading_edge_MAC = input.X_wing_root_LE + ST.Y_MAC * Math.tan(Math.toRadians(tw.Sweep_angle));
        ST.X_AC = ST.X_leading_edge_MAC + 0.25 * ST.MAC_ref;
        ST.downwash_gradient = 2 * ST.wing_lift_curve_slope / (Math.PI * ST.wing_AR_ref);
        ST.X_NP = ST.X_AC + input.tail_efficiency * input.Horizontal_tail_volume_coeff *
                (ST.tail_lift_curve_slope / ST.wing_lift_curve_slope) * (1 - ST.downwash_gradient) * ST.MAC_ref;
        ST.thrust = TW.Weight_TO[0] * input.desire_TW;
        if (!Double.isFinite(ST.thrust) || !Double.isFinite(ST.X_NP))
            throw new IllegalArgumentException("Calculated stability values are invalid. Check the input geometry.");
        return ST;
    }
}
