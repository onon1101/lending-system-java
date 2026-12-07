import type { AppIconName } from "$lib/features/dashboard/components/app-icons";

type NavigationItem = {
  href: string;
  label: string;
  icon: AppIconName;
};

type NavigationGroup = {
  label: string;
  items: readonly NavigationItem[];
};

export const navigationGroups = [
  {
    label: "工作空間",
    items: [
      { href: "/dashboard", label: "總覽", icon: "dashboard" },
      { href: "/items", label: "個人物品", icon: "package" },
      { href: "/orders", label: "借閱管理", icon: "exchange" },
    ],
  },
  {
    label: "探索",
    items: [
      { href: "/public-items", label: "公開物品", icon: "compass" },
    ],
  },
] as const satisfies readonly NavigationGroup[];

export const navigationItems = [
  ...navigationGroups.flatMap((group) => [...group.items]),
  { href: "/items/create", label: "建立物品" },
  { href: "/profile", label: "我的帳號" },
];
