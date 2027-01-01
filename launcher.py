"""Aveor offline launcher: Minecraft 1.8.9 + Forge."""
import glob
import hashlib
import json
import os
import queue
import re
import subprocess
import sys
import threading
import tkinter as tk
import uuid
from tkinter import filedialog, messagebox, ttk

import minecraft_launcher_lib as mll

# In a PyInstaller exe, __file__ is a temp folder, so use the exe's location.
ROOT = os.path.dirname(os.path.abspath(
    sys.executable if getattr(sys, "frozen", False) else __file__))
GAME_DIR = os.path.join(ROOT, "modpack")
CONFIG = os.path.join(ROOT, "launcher_config.json")
GAME_LOG = os.path.join(ROOT, "game.log")
MC_VERSION = "1.8.9"
FORGE_VERSION = "1.8.9-11.15.1.2318-1.8.9"
NO_WINDOW = getattr(subprocess, "CREATE_NO_WINDOW", 0)


def offline_uuid(name):
    """Same UUID an offline-mode server derives from the name."""
    digest = hashlib.md5(("OfflinePlayer:" + name).encode("utf-8")).digest()
    return str(uuid.UUID(bytes=digest, version=3))


def load_config():
    try:
        with open(CONFIG, encoding="utf-8") as f:
            data = json.load(f)
        return data if isinstance(data, dict) else {}
    except (OSError, ValueError):
        return {}


def is_java8_64(javaw):
    java = os.path.join(os.path.dirname(javaw), "java.exe")
    if not os.path.isfile(javaw) or not os.path.isfile(java):
        return False
    try:
        out = subprocess.run([java, "-version"], capture_output=True, text=True,
                             timeout=15, creationflags=NO_WINDOW)
    except (OSError, subprocess.SubprocessError):
        return False
    text = out.stderr + out.stdout
    return bool(re.search(r'version "1\.8\.', text)) and "64-Bit" in text


def find_java8(saved=""):
    candidates = [saved]
    if os.environ.get("JAVA_HOME"):
        candidates.append(os.path.join(os.environ["JAVA_HOME"], "bin", "javaw.exe"))
    for base in (os.environ.get("ProgramFiles"), os.environ.get("ProgramW6432")):
        if not base:
            continue
        for vendor in ("Java", "Eclipse Adoptium", "AdoptOpenJDK", "Zulu",
                       "Amazon Corretto", "BellSoft", "Microsoft"):
            candidates += glob.glob(os.path.join(base, vendor, "*", "bin", "javaw.exe"))
    for folder in os.environ.get("PATH", "").split(os.pathsep):
        candidates.append(os.path.join(folder.strip('"'), "javaw.exe"))
    return next((c for c in candidates if c and is_java8_64(c)), None)


def find_forge_id():
    versions = os.path.join(GAME_DIR, "versions")
    if not os.path.isdir(versions):
        return None
    for name in os.listdir(versions):
        if ("forge" in name.lower() and "11.15.1.2318" in name
                and os.path.isfile(os.path.join(versions, name, name + ".json"))):
            return name
    return None


class Launcher:
    def __init__(self, root):
        self.root = root
        self.events = queue.Queue()
        cfg = load_config()
        self.java_saved = cfg.get("java", "")

        root.title("Aveor Launcher")
        root.resizable(False, False)
        frame = ttk.Frame(root, padding=18)
        frame.grid()

        ttk.Label(frame, text="Username").grid(row=0, column=0, sticky="w")
        self.name = tk.StringVar(value=cfg.get("username", ""))
        ttk.Entry(frame, textvariable=self.name, width=28).grid(row=0, column=1, pady=4)

        ttk.Label(frame, text="RAM (GB)").grid(row=1, column=0, sticky="w")
        ram = cfg.get("ram", 4)
        self.ram = tk.IntVar(value=ram if ram in range(2, 9) else 4)
        ttk.Combobox(frame, textvariable=self.ram, values=list(range(2, 9)),
                     state="readonly", width=25).grid(row=1, column=1, pady=4)

        self.button = ttk.Button(frame, text="Launch", command=self.launch)
        self.button.grid(row=2, column=0, columnspan=2, sticky="ew", pady=(10, 4))
        self.bar = ttk.Progressbar(frame, length=280)
        self.bar.grid(row=3, column=0, columnspan=2, pady=4)
        self.status = tk.StringVar(value="Ready")
        ttk.Label(frame, textvariable=self.status, wraplength=280).grid(
            row=4, column=0, columnspan=2)
        root.after(100, self.poll)

    def save(self):
        with open(CONFIG, "w", encoding="utf-8") as f:
            json.dump({"username": self.name.get().strip(), "ram": self.ram.get(),
                       "java": self.java_saved}, f, indent=2)

    def launch(self):
        name = self.name.get().strip()
        if not re.fullmatch(r"[A-Za-z0-9_]{3,16}", name):
            messagebox.showerror("Username", "Use 3-16 letters, numbers or underscores.")
            return
        self.button.config(state="disabled")
        self.status.set("Looking for Java 8...")
        self.root.update_idletasks()
        java = find_java8(self.java_saved)
        if not java:
            picked = filedialog.askopenfilename(
                title="Select javaw.exe from a 64-bit Java 8 (Cancel to download one)",
                filetypes=[("javaw.exe", "javaw.exe")])
            if picked and not is_java8_64(picked):
                messagebox.showerror("Java", "That is not a 64-bit Java 8.")
                self.button.config(state="normal")
                return
            java = picked or None
        self.java_saved = java or ""
        try:
            self.save()
        except OSError as e:
            messagebox.showwarning("Settings", f"Could not save settings: {e}")
        threading.Thread(target=self.work, args=(name, self.ram.get(), java),
                         daemon=True).start()

    def work(self, name, ram, java):
        send = lambda kind, value: self.events.put((kind, value))
        callback = {"setStatus": lambda s: send("status", s),
                    "setProgress": lambda v: send("progress", v),
                    "setMax": lambda v: send("max", v)}
        try:
            os.makedirs(os.path.join(GAME_DIR, "mods"), exist_ok=True)
            marker = os.path.join(GAME_DIR, ".forge_installed")
            version = find_forge_id()
            if not version or not os.path.isfile(marker):
                send("status", "Installing Minecraft 1.8.9...")
                mll.install.install_minecraft_version(MC_VERSION, GAME_DIR, callback=callback)
                if not java:
                    java = mll.runtime.get_executable_path("jre-legacy", GAME_DIR)
                if not java:
                    raise RuntimeError("No Java 8 found. Install 64-bit Java 8.")
                send("status", "Installing Forge...")
                mll.forge.install_forge_version(FORGE_VERSION, GAME_DIR,
                                                callback=callback, java=java)
                version = find_forge_id()
                if not version:
                    raise RuntimeError("Forge did not install correctly.")
                open(marker, "w").close()
            if not java:
                java = mll.runtime.get_executable_path("jre-legacy", GAME_DIR)
            if not java:
                raise RuntimeError("No Java 8 found. Install 64-bit Java 8.")
            options = {"username": name, "uuid": offline_uuid(name), "token": "0",
                       "executablePath": java, "gameDirectory": GAME_DIR,
                       "jvmArguments": [f"-Xmx{ram}G", "-Xms1G"]}
            command = mll.command.get_minecraft_command(version, GAME_DIR, options)
            send("status", "Game running")
            send("hide", None)
            with open(GAME_LOG, "w", encoding="utf-8") as log:
                code = subprocess.run(command, cwd=GAME_DIR, stdout=log,
                                      stderr=subprocess.STDOUT,
                                      creationflags=NO_WINDOW).returncode
            if code:
                raise RuntimeError(f"Game exited with code {code}. See game.log.")
            send("done", "Ready")
        except Exception as e:
            send("error", str(e))

    def poll(self):
        while not self.events.empty():
            kind, value = self.events.get()
            if kind == "status":
                self.status.set(value)
            elif kind == "progress":
                self.bar["value"] = value
            elif kind == "max":
                self.bar["maximum"] = value
            elif kind == "hide":
                self.root.iconify()
            else:
                self.root.deiconify()
                self.button.config(state="normal")
                self.status.set("Ready" if kind == "done" else value)
                if kind == "error":
                    messagebox.showerror("Launch failed", value)
        self.root.after(100, self.poll)


if __name__ == "__main__":
    window = tk.Tk()
    Launcher(window)
    window.mainloop()
