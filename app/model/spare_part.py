from decimal import Decimal

from app.model.repair_task import normalize_money


class SparePart:
    def __init__(self, *args):
        if len(args) == 3:
            name, price, quantity = args
            part_id = f"SP-{name}"
        elif len(args) == 4:
            part_id, name, price, quantity = args
        else:
            raise ValueError("Неправильні параметри запчастини")
        if not isinstance(part_id, str) or not part_id.strip():
            raise ValueError("Ідентифікатор запчастини не може бути порожнім")
        if not isinstance(name, str) or not name.strip():
            raise ValueError("Назва запчастини не може бути порожньою")
        if not isinstance(quantity, int) or isinstance(quantity, bool) or quantity <= 0:
            raise ValueError("Кількість запчастини має бути цілим додатним числом")
        self.part_id = part_id.strip()
        self.name = name.strip()
        self.price = normalize_money(price)
        self.quantity = quantity

    def get_part_price(self) -> Decimal:
        return normalize_money(self.price * self.quantity)
