package fr.uge.valhallaBenchmarks;

value class PointValueShort {
    private final short x;
    private final short y;

    PointValueShort(short x, short y) {
        this.x = x;
        this.y = y;
    }

    public int x() { return x; }
    public int y() { return y; }
}