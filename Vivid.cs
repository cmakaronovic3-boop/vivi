using System;
using System.Drawing;
using System.Runtime.InteropServices;
using System.Windows.Forms;

class Vivid : Form
{
    [DllImport("Magnification.dll")] static extern bool MagInitialize();
    [DllImport("Magnification.dll")] static extern bool MagUninitialize();
    [DllImport("Magnification.dll")] static extern bool MagSetFullscreenColorEffect(float[] matrix);

    TrackBar sat, con;
    bool on;

    Vivid()
    {
        Text = "Vivid";
        BackColor = Color.Black;
        ForeColor = Color.White;
        Font = new Font("Segoe UI", 10);
        ClientSize = new Size(360, 320);
        FormBorderStyle = FormBorderStyle.FixedSingle;
        MaximizeBox = false;
        sat = Slider("Насыщенность", 10, 0, 200, 150);
        con = Slider("Контраст", 100, 50, 150, 115);
        Btn("Включить", 200, Color.FromArgb(255, 45, 111), delegate { on = true; Apply(); });
        Btn("Выключить", 255, Color.FromArgb(34, 34, 34), delegate { on = false; Apply(); });
    }

    TrackBar Slider(string name, int y, int min, int max, int value)
    {
        Label label = new Label { Left = 20, Top = y, Width = 320, Text = name + ": " + value + "%" };
        TrackBar bar = new TrackBar { Left = 14, Top = y + 28, Width = 332, Minimum = min, Maximum = max, Value = value, TickStyle = TickStyle.None };
        bar.ValueChanged += delegate { label.Text = name + ": " + bar.Value + "%"; if (on) Apply(); };
        Controls.Add(label);
        Controls.Add(bar);
        return bar;
    }

    void Btn(string text, int y, Color color, EventHandler click)
    {
        Button b = new Button { Text = text, Left = 20, Top = y, Width = 320, Height = 44, BackColor = color, FlatStyle = FlatStyle.Flat };
        b.FlatAppearance.BorderSize = 0;
        b.Click += click;
        Controls.Add(b);
    }

    void Apply()
    {
        float s = on ? sat.Value / 100f : 1, c = on ? con.Value / 100f : 1;
        float[] lum = { 0.2126f, 0.7152f, 0.0722f };
        float[] m = new float[25];
        for (int i = 0; i < 3; i++)
        {
            for (int j = 0; j < 3; j++) m[i * 5 + j] = c * ((1 - s) * lum[i] + (i == j ? s : 0));
            m[20 + i] = (1 - c) / 2;
        }
        m[18] = m[24] = 1;
        if (!MagSetFullscreenColorEffect(m)) MessageBox.Show("Windows не применила эффект");
    }

    [STAThread]
    static void Main()
    {
        if (!MagInitialize()) { MessageBox.Show("Magnification API недоступен"); return; }
        Application.EnableVisualStyles();
        Application.Run(new Vivid());
        MagUninitialize();
    }
}
