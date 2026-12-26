public class ArraySum {
    public static int sum(int[] values) {
        int result = 0;
        for (int index = 0; index < values.length; index++) {
            result += values[index];
        }
        return result;
    }
}
