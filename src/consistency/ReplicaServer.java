package consistency;

import java.util.*;

/**
 * Đại diện cho một Server Bản sao (Replica Store: S1, S2, hoặc S3).
 * Mỗi server duy trì:
 * - Dữ liệu nội bộ (Key-Value Datastore)
 * - Vector Clock cục bộ
 * - Nhật ký thao tác ghi (Write Log)
 */
public class ReplicaServer {
    private final String id;                         // "S1", "S2", "S3"
    private final int serverIndex;                   // 0, 1, 2
    private final VectorClock clock;                 // Đồng hồ vector cục bộ
    private final Map<String, String> dataStore;     // Bộ nhớ Key-Value
    private final Map<String, VectorClock> keyClocks; // Timestamp mới nhất theo từng khóa
    private final List<WriteOperation> writeLog;     // Lịch sử các bản ghi đã áp dụng

    public ReplicaServer(String id, int serverIndex, int totalServers) {
        this.id = id;
        this.serverIndex = serverIndex;
        this.clock = new VectorClock(totalServers);
        this.dataStore = new HashMap<>();
        this.keyClocks = new HashMap<>();
        this.writeLog = new ArrayList<>();
    }

    public String getId() {
        return id;
    }

    public int getServerIndex() {
        return serverIndex;
    }

    public VectorClock getClock() {
        return clock.copy();
    }

    public Map<String, String> getDataStore() {
        return new HashMap<>(dataStore);
    }

    public List<WriteOperation> getWriteLog() {
        return new ArrayList<>(writeLog);
    }

    /**
     * Thực hiện thao tác Ghi trực tiếp trên server này.
     * 1. Tăng đồng hồ vector cục bộ tại vị trí serverIndex.
     * 2. Cập nhật dữ liệu vào Key-Value store.
     * 3. Lưu lại bản ghi vào Write Log.
     */
    public synchronized WriteOperation executeWrite(String opId, String clientId, String key, String value) {
        clock.increment(serverIndex);
        VectorClock opClock = this.clock.copy();
        dataStore.put(key, value);
        keyClocks.put(key, opClock);
        WriteOperation op = new WriteOperation(opId, clientId, key, value, this.id, opClock);
        writeLog.add(op);
        return op;
    }

    /**
     * Thực hiện thao tác Đọc dữ liệu cục bộ.
     */
    public synchronized String executeRead(String key) {
        return dataStore.get(key);
    }

    /**
     * Áp dụng một WriteOperation từ server khác truyền sang (Write Replay / Replication).
     * 1. Tránh áp dụng trùng hoặc ghi đè giá trị mới bằng bản ghi nhân quả cũ hơn.
     * 2. Hợp nhất (merge) vector clock cục bộ với timestamp của thao tác ghi.
     * 3. Thêm vào write log cục bộ.
     */
    public synchronized void applyWrite(WriteOperation op) {
        for (WriteOperation existing : writeLog) {
            if (existing.getOperationId().equals(op.getOperationId())) {
                return;
            }
        }
        VectorClock prevKeyClock = keyClocks.get(op.getKey());
        VectorClock opClock = op.getTimestamp();
        if (prevKeyClock == null || !prevKeyClock.isGreaterThanOrEqual(opClock)) {
            dataStore.put(op.getKey(), op.getValue());
            keyClocks.put(op.getKey(), opClock);
        }
        clock.merge(opClock);
        writeLog.add(op);
    }

    /**
     * Mô phỏng đồng bộ hóa định kỳ / gossip nền giữa các server.
     */
    public synchronized void replicateTo(ReplicaServer target) {
        for (WriteOperation op : this.writeLog) {
            target.applyWrite(op);
        }
    }

    /**
     * Đặt lại trạng thái ban đầu của server.
     */
    public synchronized void reset(int totalServers) {
        dataStore.clear();
        keyClocks.clear();
        writeLog.clear();
        clock.reset();
    }

    @Override
    public String toString() {
        return id + " [Clock=" + clock + ", Data=" + dataStore + "]";
    }
}

