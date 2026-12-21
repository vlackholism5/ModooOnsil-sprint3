package kr.swdl.modooonsil.member.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDateTime;

@Getter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class Member {

    private Long memberId;
    private String farmName;
    private String representativeName;
    private String username;
    @ToString.Exclude
    private String password;
    private LocalDateTime createdAt;
    private String phoneNumber;
    private String email;
    private String farmAddress;
    private String farmAddressDetail;
    private String mainCrop;
    private String farmDescription;
    private LocalDateTime certifiedAt;
    private LocalDateTime updatedAt;
    private String farmBusinessNumber;
    private String certificationStatus;
    private LocalDateTime deletedAt;
}
