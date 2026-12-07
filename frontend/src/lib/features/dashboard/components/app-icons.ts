export const appIcons = {
  dashboard:
    "M3 3h7v7H3z M14 3h7v7h-7z M3 14h7v7H3z M14 14h7v7h-7z",
  package:
    "m12 3 9 5v8l-9 5-9-5V8l9-5Z M3 8l9 5 9-5 M12 13v8 M7.5 5.5l9 5",
  exchange:
    "M20 7H4m5-5L4 7l5 5 M4 17h16m-5-5 5 5-5 5",
  compass:
    "M22 12a10 10 0 1 1-20 0 10 10 0 0 1 20 0Z m-6-4-2 6-6 2 2-6 6-2Z",
  user:
    "M16 7a4 4 0 1 1-8 0 4 4 0 0 1 8 0Z M4 21v-2a8 8 0 0 1 16 0v2",
  logout:
    "M9 3H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h4 M10 12h11m-5-5 5 5-5 5",
} as const;

export type AppIconName = keyof typeof appIcons;
