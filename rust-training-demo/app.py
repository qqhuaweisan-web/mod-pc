import math
import random
import tkinter as tk
from tkinter import ttk

class TrainingRange:
    def __init__(self, root):
        self.root = root
        root.title("Rust Training ESP — Sandbox")
        root.geometry("1000x650")
        root.minsize(800, 540)
        root.configure(bg="#17191b")
        self.esp = tk.BooleanVar(value=True)
        self.aim = tk.BooleanVar(value=False)
        self.radius = tk.IntVar(value=170)
        self.sensitivity = tk.DoubleVar(value=0.18)
        self.targets = []
        self.cross = [500.0, 325.0]
        top = tk.Frame(root, bg="#24282b")
        top.pack(fill="x")
        tk.Label(top, text="RUST TRAINING RANGE  /  LOCAL SANDBOX", fg="#e7e7e7",
                 bg="#24282b", font=("Segoe UI", 11, "bold")).pack(side="left", padx=14, pady=10)
        tk.Label(top, text="INSERT — MENU", fg="#d18b45", bg="#24282b",
                 font=("Segoe UI", 9, "bold")).pack(side="right", padx=14)
        body = tk.Frame(root, bg="#17191b")
        body.pack(fill="both", expand=True, padx=12, pady=12)
        self.canvas = tk.Canvas(body, bg="#303a35", highlightthickness=0, cursor="crosshair")
        self.canvas.pack(side="left", fill="both", expand=True)
        self.panel = tk.Frame(body, bg="#222629", width=250, padx=14, pady=14)
        self.panel.pack(side="right", fill="y", padx=(12, 0))
        self.panel.pack_propagate(False)
        tk.Label(self.panel, text="CONTROL PANEL", bg="#222629", fg="#f0f0f0",
                 font=("Segoe UI", 12, "bold")).pack(anchor="w", pady=(0, 14))
        ttk.Checkbutton(self.panel, text="ESP overlay (sandbox targets)", variable=self.esp,
                        command=self.draw).pack(anchor="w", pady=7)
        ttk.Checkbutton(self.panel, text="Aim assist (training only)", variable=self.aim,
                        command=self.draw).pack(anchor="w", pady=7)
        tk.Label(self.panel, text="Aim radius", bg="#222629", fg="#c8c8c8").pack(anchor="w", pady=(18, 2))
        tk.Scale(self.panel, from_=50, to=300, orient="horizontal", variable=self.radius,
                 bg="#222629", fg="#eeeeee", troughcolor="#80512f", highlightthickness=0,
                 command=lambda _: self.draw()).pack(fill="x")
        tk.Label(self.panel, text="Aim smoothing", bg="#222629", fg="#c8c8c8").pack(anchor="w", pady=(12, 2))
        tk.Scale(self.panel, from_=0.05, to=0.5, resolution=0.01, orient="horizontal",
                 variable=self.sensitivity, bg="#222629", fg="#eeeeee",
                 troughcolor="#80512f", highlightthickness=0).pack(fill="x")
        tk.Label(self.panel, text="CONTROLS", bg="#222629", fg="#d18b45",
                 font=("Segoe UI", 10, "bold")).pack(anchor="w", pady=(22, 6))
        tk.Label(self.panel, text="INSERT  Toggle menu\nLeft click  Move crosshair\nR  Respawn targets\nESC  Exit",
                 justify="left", bg="#222629", fg="#c8c8c8",
                 font=("Segoe UI", 9)).pack(anchor="w")
        tk.Label(self.panel, text="Standalone demo only.\nDoes not read or modify Rust,\nother processes, memory or files.",
                 justify="left", bg="#222629", fg="#a6a6a6",
                 font=("Segoe UI", 8)).pack(side="bottom", anchor="w", pady=8)
        self.status = tk.Label(root, text="SIMULATION READY  •  NO GAME PROCESS ATTACHED",
                               bg="#24282b", fg="#a8c9a5", anchor="w", padx=14, pady=7)
        self.status.pack(fill="x")
        self.menu_open = True
        root.bind("<Insert>", self.toggle_menu)
        root.bind("<Escape>", lambda _e: root.destroy())
        root.bind("<r>", lambda _e: self.spawn_targets())
        self.canvas.bind("<Button-1>", self.set_crosshair)
        self.canvas.bind("<Configure>", lambda _e: self.draw())
        self.spawn_targets()
        self.tick()

    def toggle_menu(self, _event=None):
        self.menu_open = not self.menu_open
        if self.menu_open:
            self.panel.pack(side="right", fill="y", padx=(12, 0))
        else:
            self.panel.pack_forget()
        self.draw()

    def spawn_targets(self):
        cw = max(self.canvas.winfo_width(), 500)
        ch = max(self.canvas.winfo_height(), 350)
        self.targets = []
        for i in range(7):
            self.targets.append({"x": random.randint(70, cw - 70),
                "y": random.randint(70, ch - 70),
                "vx": random.choice([-1, 1]) * random.uniform(.45, 1.3),
                "vy": random.choice([-1, 1]) * random.uniform(.35, 1.0),
                "name": f"BOT-{i+1:02d}"})
        self.draw()

    def set_crosshair(self, event):
        self.cross = [event.x, event.y]
        self.draw()

    def tick(self):
        cw, ch = max(self.canvas.winfo_width(), 500), max(self.canvas.winfo_height(), 350)
        for t in self.targets:
            t["x"] += t["vx"]
            t["y"] += t["vy"]
            if t["x"] < 28 or t["x"] > cw - 28: t["vx"] *= -1
            if t["y"] < 28 or t["y"] > ch - 28: t["vy"] *= -1
        if self.aim.get() and self.targets:
            cx, cy = self.cross
            target = min(self.targets, key=lambda t: math.hypot(t["x"]-cx, t["y"]-cy))
            dx, dy = target["x"]-cx, target["y"]-cy
            if math.hypot(dx, dy) <= self.radius.get():
                s = self.sensitivity.get()
                self.cross[0] += dx * s
                self.cross[1] += dy * s
        self.draw()
        self.root.after(25, self.tick)

    def draw(self):
        c = self.canvas
        c.delete("all")
        cw, ch = max(c.winfo_width(), 500), max(c.winfo_height(), 350)
        c.create_rectangle(0, 0, cw, ch, fill="#344139", outline="")
        for x in range(0, cw, 48): c.create_line(x, 0, x, ch, fill="#3c4940")
        for y in range(0, ch, 48): c.create_line(0, y, cw, y, fill="#3c4940")
        c.create_text(14, 14, anchor="nw", text="LOCAL TARGET SIMULATION",
                      fill="#d2d8d0", font=("Segoe UI", 9, "bold"))
        cx, cy = self.cross
        if self.esp.get():
            for t in self.targets:
                x, y = t["x"], t["y"]
                dist = math.hypot(x-cx, y-cy)
                c.create_rectangle(x-16, y-25, x+16, y+25, outline="#ffad55", width=2)
                c.create_line(cx, cy, x, y, fill="#d18b45", dash=(3, 5))
                c.create_text(x, y-38, text=t["name"], fill="#ffe0bd", font=("Segoe UI", 9, "bold"))
                c.create_text(x, y+34, text=f"{int(dist)} px", fill="#f3d7b6", font=("Segoe UI", 8))
        if self.aim.get():
            r = self.radius.get()
            c.create_oval(cx-r, cy-r, cx+r, cy+r, outline="#d18b45", dash=(5, 5))
        c.create_line(cx-12, cy, cx+12, cy, fill="#ffffff", width=2)
        c.create_line(cx, cy-12, cx, cy+12, fill="#ffffff", width=2)
        c.create_oval(cx-3, cy-3, cx+3, cy+3, fill="#d18b45", outline="")
        c.create_text(cw-12, 14, anchor="ne",
                      text=f"ESP {'ON' if self.esp.get() else 'OFF'}  |  AIM {'ON' if self.aim.get() else 'OFF'}",
                      fill="#f0d1ad", font=("Segoe UI", 9, "bold"))

if __name__ == "__main__":
    root = tk.Tk()
    app = TrainingRange(root)
    root.mainloop()
