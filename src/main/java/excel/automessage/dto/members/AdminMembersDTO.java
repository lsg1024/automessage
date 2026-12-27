package excel.automessage.dto.members;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

public class AdminMembersDTO {

    @Getter @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Members {
        private Long userId;
        private String memberId;
        private String memberRole;

    }

}
