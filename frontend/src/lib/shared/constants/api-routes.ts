// src/lib/shared/constants/api-routes.ts

export const API_ROUTES = {
  auth: {
    login: "/api/v1/auth/login",
    logout: "/api/v1/auth/logout",
    refresh: "/api/v1/auth/refresh",
    forgotPassword: "/api/v1/auth/forgot-password",
    resetPassword: "/api/v1/auth/reset-password",
    confirmEmail: "/api/v1/auth/email-verification/confirm",
    resendEmailVerification: "/api/v1/auth/email-verification/resend",
  },
  users: {
    register: "/api/v1/user/register",
    currentUser: "/api/v1/user/whoami",
    uploadAvatar: "/api/v1/user/avatar",
  },
  borrowers: {
    list: "/api/v1/borrowers",
    create: "/api/v1/borrowers/create",
    update: "/api/v1/borrowers/update",
    linkAccount: (id: string) => `/api/v1/borrowers/${encodeURIComponent(id)}/account`,
  },
  orders: {
    manual: "/api/v1/orders/manual",
    create: "/api/v1/orders/create",
    list: "/api/v1/orders",
    action: (orderId: string, action: string) =>
      `/api/v1/orders/${encodeURIComponent(orderId)}/${encodeURIComponent(action)}`,
  },
  items: {
    create: "/api/v1/items/create",
    retrieve: (itemId: string) =>
      `/api/v1/item/retrieve/${encodeURIComponent(itemId)}`,
    update: "/api/v1/items/update",
    delete: "/api/v1/item/delete",
    list: "/api/v1/items",
    listPublic: "/api/v1/items/list/public",
    loanHistory: (itemId: string) =>
      `/api/v1/items/${encodeURIComponent(itemId)}/loan-history`,
    retrievePublic: (itemId: string) =>
      `/api/v1/items/list/public/${encodeURIComponent(itemId)}`,
    uploadCover: (itemId: string) =>
      `/api/v1/items/${encodeURIComponent(itemId)}/cover`,
  },
} as const;
