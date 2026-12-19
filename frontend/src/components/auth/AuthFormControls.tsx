import React, { useState } from 'react';
import { ArrowRight, Eye, EyeOff, KeyRound, Terminal } from 'lucide-react';

interface PasswordFieldProps {
  id: string;
  value: string;
  onChange: (value: string) => void;
  placeholder: string;
  minLength?: number;
}

/**
 * Shared password input with visibility toggle and focus glow for auth forms.
 */
export const PasswordField: React.FC<PasswordFieldProps> = ({
  id,
  value,
  onChange,
  placeholder,
  minLength,
}) => {
  const [showPassword, setShowPassword] = useState(false);

  return (
    <div>
      <label htmlFor={id} className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1.5">
        Password
      </label>
      <div className="relative group/field rounded-xl p-[1px] transition-all duration-300 bg-transparent focus-within:bg-gradient-to-r focus-within:from-blue-500 focus-within:via-indigo-500 focus-within:to-violet-500 focus-within:shadow-[0_0_20px_rgba(99,102,241,0.25)]">
        <div className="relative flex items-center bg-slate-50/70 dark:bg-dark-900 border border-slate-200 dark:border-dark-600 group-focus-within/field:border-transparent rounded-xl transition-colors">
          <div className="absolute left-3.5 flex items-center pointer-events-none text-slate-400 group-focus-within/field:text-indigo-500 transition-colors z-10">
            <KeyRound className="w-4 h-4" />
          </div>
          <input
            id={id}
            type={showPassword ? 'text' : 'password'}
            required
            minLength={minLength}
            value={value}
            onChange={(e) => onChange(e.target.value)}
            placeholder={placeholder}
            className="w-full pl-10 pr-10 py-2.5 bg-transparent rounded-xl text-sm text-slate-800 dark:text-slate-100 placeholder:text-slate-400 focus:outline-none transition"
          />
          <button
            type="button"
            onClick={() => setShowPassword((prev) => !prev)}
            className="absolute right-3.5 flex items-center text-slate-400 hover:text-slate-600 dark:hover:text-slate-300 transition z-10"
          >
            {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
          </button>
        </div>
      </div>
    </div>
  );
};

interface AuthSubmitButtonProps {
  loading: boolean;
  wakingUp: boolean;
  idleLabel: string;
  loadingLabel: string;
}

/**
 * Shared auth submit button with cold-start wake-up hint.
 */
export const AuthSubmitButton: React.FC<AuthSubmitButtonProps> = ({
  loading,
  wakingUp,
  idleLabel,
  loadingLabel,
}) => (
  <>
    <button
      type="submit"
      disabled={loading}
      className="group w-full py-3 px-5 bg-gradient-to-r from-blue-600 via-indigo-600 to-violet-600 bg-[length:200%_auto] hover:bg-right hover:shadow-[0_0_28px_rgba(99,102,241,0.55)] hover:scale-[1.01] active:scale-[0.99] text-white font-semibold text-sm rounded-xl shadow-lg shadow-indigo-500/25 transition-all duration-500 flex items-center justify-between disabled:opacity-50 mt-4"
    >
      <span className="font-mono text-xs opacity-75 group-hover:opacity-100 transition-opacity flex items-center gap-1">
        <Terminal className="w-3.5 h-3.5" />
      </span>
      <span>{loading ? loadingLabel : idleLabel}</span>
      <ArrowRight className="w-4 h-4 group-hover:translate-x-1 transition-transform" />
    </button>

    {wakingUp && (
      <p className="text-center text-xs text-slate-500 dark:text-slate-400 animate-pulse pt-1">
        Waking up server from sleep — first request may take up to a minute...
      </p>
    )}
  </>
);
