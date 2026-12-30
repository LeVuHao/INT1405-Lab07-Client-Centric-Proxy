package consistency;

import java.util.Arrays;

/**
 * Lớp đại diện cho Vector Clock (Đồng hồ Vector).
 * Được sử dụng để theo dõi thứ tự quan hệ nhân quả (causality) 
 * và phiên bản cập nhật trên 3 server bản sao (S1, S2, S3).
 */
public class VectorClock {
    private final int[] clock;

    public VectorClock(int size) {
        this.clock = new int[size];
    }

    public VectorClock(int[] values) {
        this.clock = Arrays.copyOf(values, values.length);
    }

    public int size() {
        return clock.length;
    }

    public int get(int index) {
        return clock[index];
    }

    public void increment(int index) {
        if (index >= 0 && index < clock.length) {
            clock[index]++;
        }
    }

    /**
     * Kiểm tra vector hiện tại có lớn hơn hoặc bằng vector khác (this >= other).
     * Điều kiện: ∀i, this[i] >= other[i].
     */
    public boolean isGreaterThanOrEqual(VectorClock other) {
        if (other == null) return true;
        int len = Math.min(this.clock.length, other.clock.length);
        for (int i = 0; i < len; i++) {
            if (this.clock[i] < other.clock[i]) {
                return false;
            }
        }
        return true;
    }

    /**
     * Hợp nhất vector clock bằng cách lấy giá trị lớn nhất ở từng vị trí (Component-wise Maximum).
     */
    public void merge(VectorClock other) {
        if (other == null) return;
        int len = Math.min(this.clock.length, other.clock.length);
        for (int i = 0; i < len; i++) {
            this.clock[i] = Math.max(this.clock[i], other.clock[i]);
        }
    }

    /**
     * Tạo bản sao sâu (deep copy) của VectorClock.
     */
    public VectorClock copy() {
        return new VectorClock(this.clock);
    }

    public void reset() {
        Arrays.fill(this.clock, 0);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof VectorClock)) return false;
        VectorClock that = (VectorClock) o;
        return Arrays.equals(clock, that.clock);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(clock);
    }

    /**
     * Định dạng hiển thị chuẩn theo bài giảng: (s1, s2, s3)
     */
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("(");
        for (int i = 0; i < clock.length; i++) {
            sb.append(clock[i]);
            if (i < clock.length - 1) {
                sb.append(", ");
            }
        }
        sb.append(")");
        return sb.toString();
    }
}

