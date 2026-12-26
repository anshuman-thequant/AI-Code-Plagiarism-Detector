class ComputeFactorial {
    static int calculate(int value) {
        if (value <= 1) {
            return 1;
        }
        return value * calculate(value - 1);
    }

    public static void main(String[] input) {
        System.out.println(calculate(8));
    }
}
