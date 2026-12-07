export function isNavigationActive(pathname: string, href: string): boolean {
    if (href === "/items") {
        return (
            pathname === href ||
            (pathname.startsWith("/items/") &&
        pathname !== "/items/create")
        );
    }

    return pathname === href || pathname.startsWith(`${href}/`);
}
