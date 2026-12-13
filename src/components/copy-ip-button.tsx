"use client";

import { useState } from "react";
import { Check, Copy } from "lucide-react";
import { site } from "@/config/site";

export function CopyIpButton({ compact = false }: { compact?: boolean }) {
  const [copied, setCopied] = useState(false);
  async function copy() {
    try {
      await navigator.clipboard.writeText(site.ip);
      setCopied(true);
      window.setTimeout(() => setCopied(false), 2200);
    } catch {
      const field = document.createElement("textarea");
      field.value = site.ip;
      field.style.position = "fixed";
      field.style.opacity = "0";
      document.body.append(field);
      field.select();
      document.execCommand("copy");
      field.remove();
      setCopied(true);
      window.setTimeout(() => setCopied(false), 2200);
    }
  }
  return <>
    <button className={`button ${compact ? "button-compact" : "button-primary"} ${copied ? "is-copied" : ""}`} onClick={copy} type="button">
      {copied ? <Check size={16} /> : <Copy size={16} />}
      {copied ? "IP скопирован" : "Скопировать IP"}
    </button>
    <span className={`copy-toast ${copied ? "visible" : ""}`} role="status" aria-live="polite">{copied ? `Адрес ${site.ip} скопирован` : ""}</span>
  </>;
}
