import {
  ApiContractError,
  authenticatedRequest,
} from "$lib/infrastructure/http";
import { API_ROUTES } from "$lib/shared/constants/api-routes";

type UploadAvatarResponse = {
  avatarUrl: string;
};

export async function uploadAvatar(file: File): Promise<UploadAvatarResponse> {
  const body = new FormData();
  body.append("file", file);

  const result = await authenticatedRequest<UploadAvatarResponse, FormData>(
    API_ROUTES.users.uploadAvatar,
    { method: "PUT", body },
  );

  if (
    !result ||
    typeof result.avatarUrl !== "string" ||
    !result.avatarUrl.trim()
  ) {
    throw new ApiContractError("Invalid avatar upload response");
  }

  return result;
}
