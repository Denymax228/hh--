import { useEffect, useState, type KeyboardEvent } from "react";
import { correctText } from "../api/textCorrection.ts";

export function useTextSuggestion(text: string) {
  const [suggestion, setSuggestion] = useState<string | null>(null);

  useEffect(() => {
    const query = text.trim();
    if (query.length < 2) {
      setSuggestion(null);
      return;
    }
    const controller = new AbortController();
    const timer = window.setTimeout(() => {
      correctText(query, controller.signal)
        .then((page) => {
          if (!controller.signal.aborted) {
            setSuggestion(page.suggestion);
          }
        })
        .catch(() => {
          if (!controller.signal.aborted) {
            setSuggestion(null);
          }
        });
    }, 300);
    return () => {
      window.clearTimeout(timer);
      controller.abort();
    };
  }, [text]);

  return suggestion;
}

export function useListCursor(itemCount: number) {
  const [active, setActive] = useState(-1);

  useEffect(() => {
    setActive(-1);
  }, [itemCount]);

  function onKeyDown(event: KeyboardEvent<HTMLElement>, onEnter: (index: number) => void, onClose: () => void) {
    if (itemCount <= 0) {
      return false;
    }
    if (event.key === "ArrowDown") {
      event.preventDefault();
      setActive((current) => Math.min(itemCount - 1, current + 1));
      return true;
    }
    if (event.key === "ArrowUp") {
      event.preventDefault();
      setActive((current) => Math.max(-1, current - 1));
      return true;
    }
    if (event.key === "Escape") {
      event.preventDefault();
      setActive(-1);
      onClose();
      return true;
    }
    if (event.key === "Enter" && active >= 0) {
      event.preventDefault();
      onEnter(active);
      setActive(-1);
      return true;
    }
    return false;
  }

  return { active, onKeyDown };
}
