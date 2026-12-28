"""Apenas simulações. Não importa ou inicializa o ADB do aparelho."""
import contextlib
import io
import unittest
from unittest.mock import patch

from recall import approach, COMPONENT, Projector, Stop


class Sim:
    reference = 437
    def __init__(self, current, positions=()):
        self.current = current
        self.responses = iter(positions)
        self.pulses = []
    def stable(self):
        return self.current
    def pulse(self, direction, value):
        assert self.current == value
        self.pulses.append(direction)
        self.current = next(self.responses)
        return self.current


class RecallTests(unittest.TestCase):
    def run_case(self, device, start=True, response="AJUSTAR"):
        with contextlib.redirect_stdout(io.StringIO()):
            return approach(device, start, lambda _: response)

    def test_near(self):
        for start in (431, 433, 437, 473):
            dev = Sim(start)
            self.assertEqual(self.run_case(dev), start)
            self.assertFalse(dev.pulses)

    def test_no_permission(self):
        self.assertEqual(self.run_case(Sim(362), False), 362)
        self.assertEqual(self.run_case(Sim(362), True, ""), 362)

    def test_stop(self):
        for dev in (Sim(12), Sim(380, [380]), Sim(380, [371]), Sim(380, [460])):
            with self.assertRaises(Stop):
                self.run_case(dev)

    def test_limit(self):
        dev = Sim(330, [351, 374])
        self.assertEqual(self.run_case(dev), 374)
        self.assertEqual(dev.pulses, [1, 1])

    def test_no_reverse(self):
        dev = Sim(480, [430])
        self.assertEqual(self.run_case(dev), 430)
        self.assertEqual(dev.pulses, [-1])

    def test_foreground_and_sensors(self):
        dev = Projector(dict(reference=437, serial="test", boot="test", model="t950s_be311", build="demo"))
        valid = ["test", "t950s_be311", "demo", "437","437","1","1", "topResumedActivity=ActivityRecord{x u0 "+COMPONENT+"} t1}"]
        for index in [None,0,1,2,3,4,5,6,7]:
            data = list(valid)
            if index is not None:
                data[index] = "other"
            with patch.object(dev, "read", return_value="\n".join(data)):
                if index is None:
                    self.assertEqual(dev.position(), 437)
                else:
                    with self.assertRaises(Stop):
                        dev.position()


if __name__ == "__main__":
    unittest.main()
