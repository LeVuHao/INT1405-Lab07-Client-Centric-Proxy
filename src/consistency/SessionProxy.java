package consistency;

import java.util.*;

/**
 * Proxy Quản lý Phiên (Client-Centric Session Proxy).
 * Đóng vai trò là tầng trung gian (middleware) nằm giữa Client Application
 * và các Replica Servers (S1, S2, S3).
 *
 * Chức năng cốt lõi:
 * 1. Theo dõi các vector phiên của client: V_read và V_write.
 * 2. Thực thi đảm bảo tính nhất quán:
 *    - Read-Your-Writes (RYW): V_server >= V_write
 *    - Monotonic Reads (MR): V_server >= V_read
 * 3. Phát hiện server bị tụt hậu (stale replica), tự động kéo Write Set còn thiếu
 *    từ replica cập nhật hơn và áp dụng (replay) trước khi trả dữ liệu cho client.
 */
public class SessionProxy {
    private final Map<String, ReplicaServer> replicas;

    public SessionProxy() {
        this.replicas = new LinkedHashMap<>();
    }

    public void registerReplica(ReplicaServer server) {
        replicas.put(server.getId(), server);
    }

    public ReplicaServer getReplica(String id) {
        return replicas.get(id);
    }

    public Collection<ReplicaServer> getAllReplicas() {
        return replicas.values();
    }

    /**
     * Xử lý thao tác GHI (WRITE) từ Client.
     * 1. Gửi ghi tới server mục tiêu.
     * 2. Nhận ACK kèm timestamp mới.
     * 3. Cập nhật vector V_write của Client.
     */
    public WriteOperation write(ClientSession client, String targetServerId, 
                               String opId, String key, String value) {
        ReplicaServer server = replicas.get(targetServerId);
        if (server == null) {
            throw new IllegalArgumentException("Server không tồn tại: " + targetServerId);
        }

        // Log chuẩn theo Slide 38
        System.out.println("[CLIENT] Write " + opId + " (" + key + " = '" + value + "') -> Sent to Server " + targetServerId);

        // Server ghi nhận thao tác
        WriteOperation op = server.executeWrite(opId, client.getClientId(), key, value);

        // Client cập nhật V_write
        client.updateVWrite(server.getClock());

        // Log phản hồi ACK
        System.out.println("[" + targetServerId + "] Write ACK | Client V_write updated to " + client.getVWrite());
        return op;
    }

    /**
     * Xử lý thao tác ĐỌC (READ) từ Client qua Proxy có kiểm tra tính nhất quán.
     */
    public String read(ClientSession client, String targetServerId, String readId, String key) {
        ReplicaServer server = replicas.get(targetServerId);
        if (server == null) {
            throw new IllegalArgumentException("Server không tồn tại: " + targetServerId);
        }

        System.out.println("[SYSTEM] Routing Client Read " + readId + " to Server " + targetServerId + 
                           "... " + targetServerId + " Clock = " + server.getClock());

        boolean violatedRYW = false;
        boolean violatedMR = false;

        // 1. Kiểm tra Read-Your-Writes: Server Clock có >= V_write của Client không?
        if (!server.getClock().isGreaterThanOrEqual(client.getVWrite())) {
            violatedRYW = true;
            System.out.println("[PROXY] Validation Failed! " + targetServerId + " Clock " + 
                               server.getClock() + " < Client V_write " + client.getVWrite());
            fetchAndApplyMissingWrites(server, client.getVWrite());
            if (!server.getClock().isGreaterThanOrEqual(client.getVWrite())) {
                throw new IllegalStateException("Failed to satisfy Read-Your-Writes on " + targetServerId);
            }
        }

        // 2. Kiểm tra Monotonic Reads: Server Clock có >= V_read của Client không?
        if (!server.getClock().isGreaterThanOrEqual(client.getVRead())) {
            violatedMR = true;
            System.out.println("[PROXY] Validation Failed! " + targetServerId + " Clock " + 
                               server.getClock() + " < Client V_read " + client.getVRead());
            fetchAndApplyMissingWrites(server, client.getVRead());
            if (!server.getClock().isGreaterThanOrEqual(client.getVRead())) {
                throw new IllegalStateException("Failed to satisfy Monotonic Reads on " + targetServerId);
            }
        }

        // 3. Đọc dữ liệu sau khi đảm bảo replica đã hội tụ đủ phiên bản yêu cầu
        String result = server.executeRead(key);
        client.updateVRead(server.getClock());

        if (violatedRYW || violatedMR) {
            System.out.println("[" + targetServerId + "] State Updated to " + server.getClock() + 
                               " | Read " + readId + " Executed -> Returns '" + result + "'");
        } else {
            System.out.println("[" + targetServerId + "] Validation Passed! " + targetServerId + " Clock " + 
                               server.getClock() + " >= Client Vectors | Read " + readId + " Executed -> Returns '" + result + "'");
        }

        if (violatedRYW) {
            System.out.println("[CLIENT] Read-Your-Writes Guarantee Preserved!");
        }
        if (violatedMR) {
            System.out.println("[CLIENT] Monotonic Reads Guarantee Preserved!");
        }

        return result;
    }

    /**
     * Tìm kiếm và kéo các Write Set còn thiếu từ các replica khác trong cụm
     * và áp dụng trực tiếp lên replica bị chậm (stale replica).
     */
    private void fetchAndApplyMissingWrites(ReplicaServer staleServer, VectorClock requiredClock) {
        // Tìm server nguồn có dữ liệu mới hơn cho đến khi đáp ứng đủ requiredClock
        for (ReplicaServer peer : replicas.values()) {
            if (peer.getId().equals(staleServer.getId())) continue;
            if (staleServer.getClock().isGreaterThanOrEqual(requiredClock)) break;

            List<WriteOperation> peerLog = peer.getWriteLog();
            List<WriteOperation> missingOps = new ArrayList<>();

            for (WriteOperation op : peerLog) {
                // Kiểm tra xem thao tác ghi này đã có trên staleServer chưa
                boolean alreadyApplied = false;
                for (WriteOperation existing : staleServer.getWriteLog()) {
                    if (existing.getOperationId().equals(op.getOperationId())) {
                        alreadyApplied = true;
                        break;
                    }
                }
                if (!alreadyApplied) {
                    missingOps.add(op);
                }
            }

            if (!missingOps.isEmpty()) {
                StringBuilder opNames = new StringBuilder();
                for (int i = 0; i < missingOps.size(); i++) {
                    opNames.append(missingOps.get(i).getOperationId());
                    if (i < missingOps.size() - 1) opNames.append(", ");
                }

                System.out.println("[PROXY] Fetching missing Write Set " + opNames + 
                                   " from " + peer.getId() + " -> Applying to " + staleServer.getId() + "...");

                for (WriteOperation missingOp : missingOps) {
                    staleServer.applyWrite(missingOp);
                }
            }
        }
    }

    /**
     * Mô phỏng đọc trực tiếp KHÔNG qua Proxy (Direct Read)
     * Dùng để chứng minh lỗi bất thường (Anomaly) khi không có Proxy bảo vệ.
     */
    public String readDirectWithoutProxy(ClientSession client, String targetServerId, String readId, String key) {
        ReplicaServer server = replicas.get(targetServerId);
        if (server == null) {
            throw new IllegalArgumentException("Unknown ReplicaServer: " + targetServerId);
        }
        System.out.println("[SYSTEM-DIRECT] Bypass Proxy -> Querying " + targetServerId + " directly for key '" + key + "'...");
        String val = server.executeRead(key);
        System.out.println("[" + targetServerId + "] Directly Returns: '" + val + "' (Server Clock = " + server.getClock() + ")");
        return val;
    }
}
