using Godot;

public partial class CameraZoom : Camera2D
{
    [Export] public float MinZoom { get; set; } = 1.0f;
    [Export] public float MaxZoom { get; set; } = 4.5f;
    [Export] public float ZoomStep { get; set; } = 1.15f;
    [Export] public float Smoothness { get; set; } = 12.0f;

    private Vector2 _targetZoom = new(2.5f, 2.5f);

    public override void _Ready()
    {
        _targetZoom = Zoom;
    }

    public void SetMapBounds(float left, float right, float top, float bottom)
    {
        LimitLeft = Mathf.RoundToInt(left);
        LimitRight = Mathf.RoundToInt(right);
        LimitTop = Mathf.RoundToInt(top);
        LimitBottom = Mathf.RoundToInt(bottom);
    }

    public void SnapToTarget()
    {
        ResetSmoothing();
    }

    public override void _Process(double delta)
    {
        Zoom = Zoom.Lerp(_targetZoom, 1.0f - Mathf.Exp(-Smoothness * (float)delta));
    }

    public override void _UnhandledInput(InputEvent @event)
    {
        if (@event is InputEventMouseButton mouse && mouse.Pressed)
        {
            if (mouse.ButtonIndex == MouseButton.WheelUp)
                ChangeZoom(ZoomStep);
            else if (mouse.ButtonIndex == MouseButton.WheelDown)
                ChangeZoom(1.0f / ZoomStep);
        }

        if (@event is InputEventKey key && key.Pressed && !key.Echo)
        {
            Key pressedKey = key.PhysicalKeycode == Key.None ? key.Keycode : key.PhysicalKeycode;
            if (pressedKey == Key.Equal || pressedKey == Key.KpAdd)
                ChangeZoom(ZoomStep);
            else if (pressedKey == Key.Minus || pressedKey == Key.KpSubtract)
                ChangeZoom(1.0f / ZoomStep);
            else if (pressedKey == Key.Key0)
                _targetZoom = new Vector2(2.5f, 2.5f);
        }
    }

    private void ChangeZoom(float factor)
    {
        float zoom = Mathf.Clamp(_targetZoom.X * factor, MinZoom, MaxZoom);
        _targetZoom = new Vector2(zoom, zoom);
    }
}
