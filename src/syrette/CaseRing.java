package syrette;

/**
 * 케이스 칸 번호 → 방향. 케이스 창(CaseMenu)과 H 휠(WheelScreen)이 같이 씀.
 * D 12-26: 0~3번 = 12·3·6·9시 고정(케이스 크기와 상관없이 늘 같은 자리), 4~7번은 그 사이 가운데에 하나씩.
 */
public final class CaseRing {
    private static final int[] DEG = {0, 90, 180, 270, 45, 315, 135, 225};
    /** 넣을 수 있는 가장 많은 칸 수 */
    public static final int MAX = DEG.length;

    private CaseRing() {}

    /** i번 칸의 각도(도). 0 = 12시, 시계 방향 */
    public static int degrees(int i) { return DEG[i]; }

    /** 화면 각도(라디안, 오른쪽 = 0, 아래 = +) */
    public static double angle(int i) { return Math.toRadians(DEG[i] - 90); }

    /** 각도(도)에서 가장 가까운 칸 */
    public static int nearest(double deg, int size) {
        int best = -1;
        double bd = 999;
        for (int i = 0; i < size; i++) {
            double d = Math.abs(((deg - DEG[i]) % 360 + 540) % 360 - 180);
            if (d < bd) { bd = d; best = i; }
        }
        return best;
    }

    /** i번 칸 부채꼴의 {시작, 끝} 각도(도): 양옆 칸과의 가운데까지 */
    public static double[] span(int i, int size) {
        int prev = 360, next = 360;
        for (int k = 0; k < size; k++) {
            if (k == i) continue;
            int d = Math.floorMod(DEG[k] - DEG[i], 360);
            next = Math.min(next, d);
            prev = Math.min(prev, 360 - d);
        }
        return new double[]{DEG[i] - prev / 2.0, DEG[i] + next / 2.0};
    }
}
