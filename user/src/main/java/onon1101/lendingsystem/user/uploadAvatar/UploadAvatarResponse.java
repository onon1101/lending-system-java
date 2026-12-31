package onon1101.lendingsystem.user.uploadAvatar;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "上傳使用者頭像結果")
public record UploadAvatarResponse(

        @Schema(description = "頭像公開網址")
        String avatarUrl
) {

    public static UploadAvatarResponse from(
            UploadAvatarResult result
    ) {
        return new UploadAvatarResponse(result.avatarUrl());
    }
}
