package br.com.thales.easyracha.model;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "matches")
public class Match {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Column(nullable = false)
    @Size(min = 3, max = 255)
    private String location;

    @Size(max = 60)
    private String sport = "Futebol Society";

    @NotNull
    @Column(nullable = false)
    private LocalDateTime dateTime;

    @NotNull
    @Column(nullable = false)
    @Positive
    private BigDecimal courtCost;

    @NotNull
    @Column(nullable = false)
    @Positive
    private Integer maxPlayers;

    @Size(max = 120)
    @Column(name = "pix_key")
    private String pixKey;

    private Boolean finished = false;

    @Column(name = "creator_name")
    private String creatorName;

    @OneToMany(mappedBy = "match", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Attendance> attendances = new ArrayList<>();

    public long getConfirmedCount() {
        if (attendances == null) {
            return 0;
        }
        return attendances.stream()
                .filter(a -> Boolean.TRUE.equals(a.getConfirmed()))
                .count();
    }
}
