import math
from typing import Tuple

class ZoomEngine:
    """
    Calculates animated smooth zoom and pan easing curves (Ease-In / Ease-Out)
    between camera positions, ensuring smooth camera movement instead of hard cuts.
    """
    def __init__(self, transition_duration: float = 0.5):
        self.transition_duration = transition_duration

    @staticmethod
    def ease_in_out_cubic(t: float) -> float:
        """Cubic easing function (Ease-In-Out) between 0.0 and 1.0."""
        if t <= 0.0:
            return 0.0
        if t >= 1.0:
            return 1.0
        if t < 0.5:
            return 4.0 * t * t * t
        else:
            p = 2.0 * t - 2.0
            return 0.5 * p * p * p + 1.0

    def interpolate_crop(
        self,
        from_box: Tuple[int, int, int, int],
        to_box: Tuple[int, int, int, int],
        progress: float
    ) -> Tuple[int, int, int, int]:
        """
        Interpolates bounding boxes (x, y, w, h) based on cubic easing progress.
        """
        factor = self.ease_in_out_cubic(progress)
        
        fx, fy, fw, fh = from_box
        tx, ty, tw, th = to_box
        
        curr_x = int(fx + (tx - fx) * factor)
        curr_y = int(fy + (ty - fy) * factor)
        curr_w = int(fw + (tw - fw) * factor)
        curr_h = int(fh + (th - fh) * factor)
        
        return (curr_x, curr_y, curr_w, curr_h)
