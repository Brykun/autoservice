from decimal import Decimal

import pytest

from app.model.estimate import Estimate
from app.model.repair_task import RepairTask
from app.model.spare_part import SparePart


def test_spare_part_and_estimate():
    part = SparePart("Фільтр", "12.345", 2)
    task = RepairTask("Заміна", "100.125")
    estimate = Estimate()
    assert part.price == Decimal("12.35")
    assert part.get_part_price() == Decimal("24.70")
    assert estimate.calculate_total([task], [part]) == Decimal("124.83")


@pytest.mark.parametrize("quantity", [0, -1, 1.5, True])
def test_spare_part_quantity(quantity):
    with pytest.raises(ValueError):
        SparePart("Запчастина", "10", quantity)
