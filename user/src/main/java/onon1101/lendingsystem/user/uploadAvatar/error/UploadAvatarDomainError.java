package onon1101.lendingsystem.user.uploadAvatar.error;

import onon1101.lendingsystem.shared.domain.DomainError;

public final class UploadAvatarDomainError extends DomainError {


    public static final UploadAvatarDomainError INVALID_IMAGE =
            new UploadAvatarDomainError(
                    "User.InvalidAvatar",
                    "頭像圖片格式錯誤");

    public static final UploadAvatarDomainError TOO_LARGE =
            new UploadAvatarDomainError(
                    "User.AvatarTooLarge",
                    "頭像圖片不可超過 5 MB");

    public static final UploadAvatarDomainError USER_NOT_FOUND =
            new UploadAvatarDomainError(
                    "User.NotFound",
                    "找不到使用者");

    public static final UploadAvatarDomainError UPDATE_CONFLICT =
            new UploadAvatarDomainError(
                    "User.AvatarUpdateConflict",
                    "頭像已被其他請求更新");

    public static final UploadAvatarDomainError CONVERSION_FAILED =
            new UploadAvatarDomainError(
                    "User.AvatarConversionFailed",
                    "頭像轉換失敗");

    private UploadAvatarDomainError(
            String code,
            String message) {

        super(code, message);
    }
}
