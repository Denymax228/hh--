import { createContext, useCallback, useContext, useMemo, useState, type ReactNode } from "react";
import { LeaveConfirm } from "./components/LeaveConfirm.tsx";

type UnsavedChangesValue = {
  dirty: boolean;
  setDirty: (dirty: boolean) => void;
  confirmLeave: () => Promise<boolean>;
};

const UnsavedChangesContext = createContext<UnsavedChangesValue | null>(null);

export function UnsavedChangesProvider({ children }: { children: ReactNode }) {
  const [dirty, setDirty] = useState(false);
  const [pending, setPending] = useState<((leave: boolean) => void) | null>(null);

  const confirmLeave = useCallback(() => {
    if (!dirty) {
      return Promise.resolve(true);
    }
    return new Promise<boolean>((resolve) => {
      setPending(() => resolve);
    });
  }, [dirty]);

  const value = useMemo(
    () => ({
      dirty,
      setDirty,
      confirmLeave,
    }),
    [confirmLeave, dirty],
  );

  function finish(leave: boolean) {
    pending?.(leave);
    setPending(null);
  }

  return (
    <UnsavedChangesContext.Provider value={value}>
      {children}
      {pending ? <LeaveConfirm onStay={() => finish(false)} onLeave={() => finish(true)} /> : null}
    </UnsavedChangesContext.Provider>
  );
}

export function useUnsavedChanges() {
  const value = useContext(UnsavedChangesContext);
  if (!value) {
    throw new Error("useUnsavedChanges must be used inside UnsavedChangesProvider");
  }
  return value;
}
