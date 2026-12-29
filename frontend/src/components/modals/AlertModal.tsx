import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { CheckCircle2, AlertTriangle, XCircle, Info, X, Trash2 } from 'lucide-react';

export type AlertType = 'success' | 'error' | 'warning' | 'info';

export interface AlertState {
  open: boolean;
  type: AlertType;
  title: string;
  message: string;
  isConfirm?: boolean;
  confirmLabel?: string;
  cancelLabel?: string;
  onConfirm?: () => void;
}

interface AlertContextValue {
  showAlert: (type: AlertType, title: string, message: string) => void;
  showConfirm: (
    title: string,
    message: string,
    onConfirm: () => void,
    options?: { type?: AlertType; confirmLabel?: string; cancelLabel?: string },
  ) => void;
  closeAlert: () => void;
}

const AlertContext = createContext<AlertContextValue | null>(null);

let externalShowAlert: ((type: AlertType, title: string, message: string) => void) | null = null;

export function triggerGlobalAlert(type: AlertType, title: string, message: string) {
  if (externalShowAlert) {
    externalShowAlert(type, title, message);
  }
}

export const AlertProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [alert, setAlert] = useState<AlertState>({
    open: false,
    type: 'info',
    title: '',
    message: '',
  });

  const showAlert = useCallback((type: AlertType, title: string, message: string) => {
    setAlert({ open: true, type, title, message, isConfirm: false });
  }, []);

  const showConfirm = useCallback(
    (
      title: string,
      message: string,
      onConfirm: () => void,
      options?: { type?: AlertType; confirmLabel?: string; cancelLabel?: string },
    ) => {
      setAlert({
        open: true,
        type: options?.type ?? 'error',
        title,
        message,
        isConfirm: true,
        confirmLabel: options?.confirmLabel ?? 'Delete',
        cancelLabel: options?.cancelLabel ?? 'Cancel',
        onConfirm,
      });
    },
    [],
  );

  const closeAlert = useCallback(() => {
    setAlert((prev) => ({ ...prev, open: false, onConfirm: undefined }));
  }, []);

  const handleConfirm = useCallback(() => {
    const fn = alert.onConfirm;
    closeAlert();
    fn?.();
  }, [alert.onConfirm, closeAlert]);

  useEffect(() => {
    externalShowAlert = showAlert;
    return () => {
      externalShowAlert = null;
    };
  }, [showAlert]);

  useEffect(() => {
    if (!alert.open) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') closeAlert();
      else if (e.key === 'Enter' && !alert.isConfirm) closeAlert();
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [alert.open, alert.isConfirm, closeAlert]);

  const styles = {
    success: {
      icon: CheckCircle2,
      ring: 'bg-emerald-50 text-emerald-600',
      btn: 'bg-emerald-600 hover:bg-emerald-700 focus:ring-emerald-500/30',
    },
    error: {
      icon: alert.isConfirm ? Trash2 : XCircle,
      ring: 'bg-red-50 text-red-600',
      btn: 'bg-red-600 hover:bg-red-700 focus:ring-red-500/30',
    },
    warning: {
      icon: AlertTriangle,
      ring: 'bg-amber-50 text-amber-600',
      btn: 'bg-amber-600 hover:bg-amber-700 focus:ring-amber-500/30',
    },
    info: {
      icon: Info,
      ring: 'bg-blue-50 text-blue-600',
      btn: 'bg-blue-600 hover:bg-blue-700 focus:ring-blue-500/30',
    },
  }[alert.type];

  const Icon = styles.icon;

  return (
    <AlertContext.Provider value={{ showAlert, showConfirm, closeAlert }}>
      {children}
      {alert.open && (
        <div
          className="animate-backdrop fixed inset-0 z-50 flex items-center justify-center bg-gray-900/40 p-4 backdrop-blur-[2px]"
          role="alertdialog"
          aria-modal="true"
          aria-labelledby="awe-alert-title"
          aria-describedby="awe-alert-message"
          onClick={closeAlert}
        >
          <div
            className="animate-modal relative w-full max-w-md rounded-lg border border-gray-200 bg-white p-6 shadow-xl"
            onClick={(e) => e.stopPropagation()}
          >
            <button
              onClick={closeAlert}
              className="absolute right-4 top-4 rounded-md p-1 text-gray-400 hover:bg-gray-100 hover:text-gray-600"
              aria-label="Close alert"
            >
              <X className="h-4 w-4" />
            </button>

            <div className="flex items-start gap-3.5">
              <div className={`flex h-9 w-9 shrink-0 items-center justify-center rounded-full ${styles.ring}`}>
                <Icon className="h-5 w-5" />
              </div>
              <div className="min-w-0 flex-1 pr-4">
                <h2 id="awe-alert-title" className="text-[15px] font-semibold text-gray-900">
                  {alert.title}
                </h2>
                <p id="awe-alert-message" className="mt-1 text-[13px] leading-relaxed text-gray-600">
                  {alert.message}
                </p>
              </div>
            </div>

            <div className="mt-5 flex items-center justify-end gap-2">
              {alert.isConfirm ? (
                <>
                  <button type="button" onClick={closeAlert} className="btn-secondary">
                    {alert.cancelLabel ?? 'Cancel'}
                  </button>
                  <button
                    type="button"
                    onClick={handleConfirm}
                    className={`inline-flex items-center justify-center rounded-md px-3.5 py-2 text-[13px] font-medium text-white shadow-sm transition-colors focus:outline-none focus:ring-2 ${styles.btn}`}
                    autoFocus
                  >
                    {alert.confirmLabel ?? 'Confirm'}
                  </button>
                </>
              ) : (
                <button
                  type="button"
                  onClick={closeAlert}
                  className={`inline-flex min-w-[76px] items-center justify-center rounded-md px-4 py-2 text-[13px] font-medium text-white shadow-sm transition-colors focus:outline-none focus:ring-2 ${styles.btn}`}
                  autoFocus
                >
                  OK
                </button>
              )}
            </div>
          </div>
        </div>
      )}
    </AlertContext.Provider>
  );
};

export function useAlert() {
  const ctx = useContext(AlertContext);
  if (!ctx) throw new Error('useAlert must be used inside AlertProvider');
  return ctx;
}
