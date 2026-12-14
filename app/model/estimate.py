from decimal import Decimal, ROUND_HALF_UP

from app.model.repair_task import normalize_money


class Estimate:
    def __init__(self, estimate_id: str = "EST-WO-DEMO"):
        self.estimate_id = estimate_id
        self.total = Decimal("0").quantize(Decimal("0.01"), rounding=ROUND_HALF_UP)

    def calculate_total(self, tasks: list, parts: list) -> Decimal:
        total = Decimal("0").quantize(Decimal("0.01"), rounding=ROUND_HALF_UP)
        for task in tasks:
            if not task.additional or task.approval_status.value == "APPROVED":
                total += task.price
        for part in parts:
            total += part.get_part_price()
        self.total = normalize_money(total)
        return self.total
