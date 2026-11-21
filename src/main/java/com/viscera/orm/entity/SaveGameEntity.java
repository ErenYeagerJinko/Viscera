package com.viscera.orm.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serializable;
import java.util.Objects;

/**
 * JPA entity representing a binary serialized saved game snapshot per GDD §8.6 and plan.md §2.2.1.
 *
 * <p>Maps to the {@code save_game} table. Stores one active save slot per player
 * with binary payload verification data.</p>
 */
@Entity
@Table(name = "save_game")
public class SaveGameEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "save_id", nullable = false, length = 64)
    private String saveId;

    @Column(name = "player_id", nullable = false, unique = true, length = 64)
    private String playerId;

    @Lob
    @JdbcTypeCode(SqlTypes.VARBINARY)
    @Column(name = "snapshot_bytes", nullable = false)
    private byte[] snapshotBytes;

    @Column(name = "generator_version", nullable = false)
    private int generatorVersion;

    @Column(name = "updated_at", nullable = false, length = 64)
    private String updatedAt;

    /**
     * Default constructor required by JPA specification.
     */
    public SaveGameEntity() {
    }

    /**
     * Constructs a fully initialized SaveGameEntity.
     *
     * @param saveId unique save slot identifier (UUID)
     * @param playerId associated player profile identifier
     * @param snapshotBytes serialized binary game snapshot
     * @param generatorVersion world generator version check
     * @param updatedAt ISO-8601 update timestamp string
     */
    public SaveGameEntity(String saveId, String playerId, byte[] snapshotBytes, int generatorVersion, String updatedAt) {
        this.saveId = saveId;
        this.playerId = playerId;
        this.snapshotBytes = snapshotBytes != null ? snapshotBytes.clone() : new byte[0];
        this.generatorVersion = generatorVersion;
        this.updatedAt = updatedAt;
    }

    public String getSaveId() {
        return saveId;
    }

    public void setSaveId(String saveId) {
        this.saveId = saveId;
    }

    public String getPlayerId() {
        return playerId;
    }

    public void setPlayerId(String playerId) {
        this.playerId = playerId;
    }

    public byte[] getSnapshotBytes() {
        return snapshotBytes != null ? snapshotBytes.clone() : new byte[0];
    }

    public void setSnapshotBytes(byte[] snapshotBytes) {
        this.snapshotBytes = snapshotBytes != null ? snapshotBytes.clone() : new byte[0];
    }

    public int getGeneratorVersion() {
        return generatorVersion;
    }

    public void setGeneratorVersion(int generatorVersion) {
        this.generatorVersion = generatorVersion;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SaveGameEntity that = (SaveGameEntity) o;
        return Objects.equals(saveId, that.saveId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(saveId);
    }

    @Override
    public String toString() {
        return "SaveGameEntity{" +
                "saveId='" + saveId + '\'' +
                ", playerId='" + playerId + '\'' +
                ", generatorVersion=" + generatorVersion +
                ", updatedAt='" + updatedAt + '\'' +
                '}';
    }
}
