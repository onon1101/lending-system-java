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
    register: "/api/v1/users",
    currentUser: "/api/v1/users/me",
    uploadAvatar: "/api/v1/users/me/avatar",
  },
  borrowers: {
    list: "/api/v1/borrowers",
    create: "/api/v1/borrowers",
    update: (id: string) => `/api/v1/borrowers/${encodeURIComponent(id)}`,
    linkAccount: (id: string) => `/api/v1/borrowers/${encodeURIComponent(id)}/account`,
  },
  orders: {
    manual: "/api/v1/orders/manual",
    create: "/api/v1/orders",
    list: "/api/v1/orders",
    action: (orderId: string, action: string) =>
      `/api/v1/orders/${encodeURIComponent(orderId)}/${encodeURIComponent(action)}`,
  },
  items: {
    create: "/api/v1/items",
    retrieve: (itemId: string) =>
      `/api/v1/items/${encodeURIComponent(itemId)}`,
    update: (id: string) => `/api/v1/items/${encodeURIComponent(id)}`,
    delete: (id: string) => `/api/v1/items/${encodeURIComponent(id)}`,
    list: "/api/v1/items",
    listPublic: "/api/v1/public/items",
    loanHistory: (itemId: string) =>
      `/api/v1/items/${encodeURIComponent(itemId)}/loan-history`,
    retrievePublic: (itemId: string) =>
      `/api/v1/public/items/${encodeURIComponent(itemId)}`,
    uploadCover: (itemId: string) =>
      `/api/v1/items/${encodeURIComponent(itemId)}/cover`,
  },
} as const;
