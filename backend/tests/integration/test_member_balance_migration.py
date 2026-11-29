from decimal import Decimal
from importlib.util import module_from_spec, spec_from_file_location
from pathlib import Path

from alembic.operations import Operations
from alembic.runtime.migration import MigrationContext
from sqlalchemy import Engine, text

from app.adapters.orm import metadata


def test_migration_backfills_exact_member_amounts_from_existing_expenses(
    schema_engine: Engine,
) -> None:
    metadata.drop_all(schema_engine)
    versions = Path(__file__).resolve().parents[2] / "alembic" / "versions"
    for filename in (
        "cfdd36d6a935_create_group_persistence_tables.py",
        "9585d0a70fb9_create_group_persistence_tables.py",
    ):
        spec = spec_from_file_location(filename, versions / filename)
        assert spec is not None
        assert spec.loader is not None
        migration = module_from_spec(spec)
        spec.loader.exec_module(migration)
        with schema_engine.begin() as connection:
            with Operations.context(MigrationContext.configure(connection)):
                migration.upgrade()

    with schema_engine.begin() as connection:
        connection.execute(
            text("""
                INSERT INTO groups (id, name)
                VALUES ('household', 'Household'), ('trip', 'Trip')
            """)
        )
        connection.execute(
            text("""
                INSERT INTO members (group_id, id, name)
                VALUES ('household', 'user1', 'User 1'),
                       ('household', 'user2', 'User 2'),
                       ('household', 'user3', 'User 3'),
                       ('trip', 'user1', 'User 1'),
                       ('trip', 'user2', 'User 2')
            """)
        )
        connection.execute(
            text("""
                INSERT INTO categories (id, name)
                VALUES ('00000000-0000-0000-0000-000000000001', 'Groceries')
            """)
        )
        connection.execute(
            text("""
                INSERT INTO expenses
                    (group_id, id, amount, currency, payer_id, date, category_id)
                VALUES ('household', 'old', 10.005, 'EUR', 'user1',
                        DATE '2026-11-01', '00000000-0000-0000-0000-000000000001'),
                       ('trip', 'old', 20, 'EUR', 'user2',
                        DATE '2026-11-01', '00000000-0000-0000-0000-000000000001')
            """)
        )
        connection.execute(
            text("""
                INSERT INTO allocations
                    (group_id, expense_id, receiver_id, amount, currency)
                VALUES ('household', 'old', 'user1', 3.335, 'EUR'),
                       ('household', 'old', 'user2', 3.335, 'EUR'),
                       ('household', 'old', 'user3', 3.335, 'EUR'),
                       ('trip', 'old', 'user1', 5, 'EUR'),
                       ('trip', 'old', 'user2', 15, 'EUR')
            """)
        )

    path = versions / "6b7c8d9e0f12_store_member_settlement_balances.py"
    spec = spec_from_file_location("member_balance_migration", path)
    assert spec is not None
    assert spec.loader is not None
    migration = module_from_spec(spec)
    spec.loader.exec_module(migration)

    with schema_engine.begin() as connection:
        with Operations.context(MigrationContext.configure(connection)):
            migration.upgrade()
        amounts = connection.execute(
            text("""
                SELECT group_id, id, settlement_balance FROM members
                ORDER BY group_id, id
            """)
        ).all()

    assert amounts == [
        ("household", "user1", Decimal("6.670")),
        ("household", "user2", Decimal("-3.335")),
        ("household", "user3", Decimal("-3.335")),
        ("trip", "user1", Decimal("-5")),
        ("trip", "user2", Decimal("5")),
    ]
