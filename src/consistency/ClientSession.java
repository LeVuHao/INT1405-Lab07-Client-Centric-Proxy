package consistency;

/**
 * Đại diện cho Phiên làm việc của Client (Client Session Context).
 * Theo dõi 2 vector timestamps theo chuẩn bài giảng (Slide 31):
 * - V_write: Đại diện cho các phiên bản ghi mới nhất do chính client này thực hiện.
 * - V_read:  Đại diện cho các phiên bản mới nhất mà client đã quan sát được qua các lần đọc.
 */
public class ClientSession {
    private final String clientId;
    private final VectorClock vWrite;
    private final VectorClock vRead;

    public ClientSession(String clientId, int totalServers) {
        this.clientId = clientId;
        this.vWrite = new VectorClock(totalServers);
        this.vRead = new VectorClock(totalServers);
    }

    public String getClientId() {
        return clientId;
    }

    public VectorClock getVWrite() {
        return vWrite.copy();
    }

    public VectorClock getVRead() {
        return vRead.copy();
    }

    /**
     * Cập nhật V_write sau khi nhận phản hồi ghi (ACK) từ server:
     * V_write = max(V_write, serverClock)
     */
    public void updateVWrite(VectorClock serverClock) {
        this.vWrite.merge(serverClock);
    }

    /**
     * Cập nhật V_read sau khi đọc thành công dữ liệu từ server:
     * V_read = max(V_read, serverClock)
     */
    public void updateVRead(VectorClock serverClock) {
        this.vRead.merge(serverClock);
    }

    public void reset() {
        vWrite.reset();
        vRead.reset();
    }

    @Override
    public String toString() {
        return "Session[" + clientId + " | V_write=" + vWrite + ", V_read=" + vRead + "]";
    }
}

