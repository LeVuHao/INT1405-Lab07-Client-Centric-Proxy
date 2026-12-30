package consistency;

/**
 * Đại diện cho một thao tác Ghi (Write Operation / Write Set).
 * Chứa thông tin về dữ liệu cập nhật và vector timestamp tương ứng.
 */
public class WriteOperation {
    private final String operationId;      // Ví dụ: W1, W2
    private final String clientId;         // ID của client gửi yêu cầu
    private final String key;              // Khóa (VD: "Profile Name")
    private final String value;            // Giá trị mới (VD: "Alice")
    private final String originServerId;   // Server gốc nhận ghi (VD: "S1")
    private final VectorClock timestamp;   // Vector clock tại thời điểm ghi

    public WriteOperation(String operationId, String clientId, String key, String value, 
                          String originServerId, VectorClock timestamp) {
        this.operationId = operationId;
        this.clientId = clientId;
        this.key = key;
        this.value = value;
        this.originServerId = originServerId;
        this.timestamp = timestamp.copy();
    }

    public String getOperationId() {
        return operationId;
    }

    public String getClientId() {
        return clientId;
    }

    public String getKey() {
        return key;
    }

    public String getValue() {
        return value;
    }

    public String getOriginServerId() {
        return originServerId;
    }

    public VectorClock getTimestamp() {
        return timestamp.copy();
    }

    @Override
    public String toString() {
        return operationId + " (" + key + " = '" + value + "', Clock = " + timestamp + ")";
    }
}

