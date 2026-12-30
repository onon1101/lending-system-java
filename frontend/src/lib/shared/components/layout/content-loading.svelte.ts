import { getContext, onDestroy, setContext } from "svelte";

const key = Symbol("content-loading");
type Register = (pending: () => boolean) => () => void;

export function provideContentLoading() {
  let requests = $state<Array<() => boolean>>([]);
  setContext<Register>(key, (pending) => {
    requests = [...requests, pending];
    return () => { requests = requests.filter((request) => request !== pending); };
  });
  return { get pending() { return requests.some((request) => request()); } };
}

// Register during component initialization; hidden children still mount and load.
export function trackContentLoading(pending: () => boolean) {
  const register = getContext<Register | undefined>(key);
  if (register) onDestroy(register(pending));
}
