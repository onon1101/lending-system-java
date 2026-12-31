export const appIcons = {
  image:
      'M3 5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2Z M3 17l5-5 4 4 4-6 5 7 M10 8a1.5 1.5 0 1 1-3 0 1.5 1.5 0 1 1 3 0',
  history: 'M3 11a9 9 0 1 1 2.6 7.4 M3 4v7h7 M12 7v5l3 2',
  share:
      'M21 5a3 3 0 1 1-6 0 3 3 0 1 1 6 0 M9 12a3 3 0 1 1-6 0 3 3 0 1 1 6 0 M21 19a3 3 0 1 1-6 0 3 3 0 1 1 6 0 M8.6 10.5l6.8-4 M8.6 13.5l6.8 4',
  dashboard: 'M3 3h7v7H3z M14 3h7v7h-7z M3 14h7v7H3z M14 14h7v7h-7z',
  package: 'm12 3 9 5v8l-9 5-9-5V8l9-5Z M3 8l9 5 9-5 M12 13v8 M7.5 5.5l9 5',
  exchange: 'M20 7H4m5-5L4 7l5 5 M4 17h16m-5-5 5 5-5 5',
  compass: 'M22 12a10 10 0 1 1-20 0 10 10 0 0 1 20 0Z m-6-4-2 6-6 2 2-6 6-2Z',
  users:
      'M17 21v-2a6 6 0 0 0-6-6H8a6 6 0 0 0-6 6v2 M13 7a4 4 0 1 1-8 0 4 4 0 0 1 8 0 M17 4a4 4 0 0 1 0 7.5 M19 14a6 6 0 0 1 3 5v2',
  edit: 'M4 16L16 4q2-2 4 0t0 4L8 20l-5 1zM14 6l4 4',
  link:
      'M10 13a5 5 0 0 0 7 0l4-4a5 5 0 0 0-7-7l-2 2 M14 11a5 5 0 0 0-7 0l-4 4a5 5 0 0 0 7 7l2-2',
  plus: 'M12 5v14M5 12h14',
  user: 'M16 7a4 4 0 1 1-8 0 4 4 0 0 1 8 0Z M4 21v-2a8 8 0 0 1 16 0v2',
  logout: 'M9 3H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h4 M10 12h11m-5-5 5 5-5 5',
  clock: 'M21 12a9 9 0 1 1-18 0 9 9 0 1 1 18 0Z M12 7v5l3 2',
  info: 'M21 12a9 9 0 1 1-18 0 9 9 0 1 1 18 0Z M12 11v5 M12 7v2',
  home:
      'm4 12 8-8 8 8 M6 10.5V19a1 1 0 0 0 1 1h3v-3a1 1 0 0 1 1-1h2a1 1 0 0 1 1 1v3h3a1 1 0 0 0 1-1v-8.5',
  'chevron-right': 'm9 5 7 7-7 7',
} as const;

export type AppIconName = keyof typeof appIcons;
