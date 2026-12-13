import { useEffect, useState, useCallback } from "react";
import { getCategories } from "./api";

/**
 * Loads categories once and exposes a id -> name resolver.
 */
export default function useCategories() {
  const [byId, setById] = useState({});

  useEffect(() => {
    getCategories()
      .then((list) => {
        const map = {};
        list.forEach((c) => (map[c.id] = c.name));
        setById(map);
      })
      .catch((e) => console.warn("Could not load categories", e));
  }, []);

  const categoryName = useCallback(
    (id) => {
      if (id === null || id === undefined) return "-";
      return byId[id] || `#${id}`;
    },
    [byId]
  );

  return { categoryName };
}
