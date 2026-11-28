"""Remove the unused group change log.

Revision ID: 8c29f0d1a2b3
Revises: 4e7c00000001
"""

from collections.abc import Sequence

import sqlalchemy as sa
from alembic import op

revision: str = "8c29f0d1a2b3"
down_revision: str | Sequence[str] | None = "4e7c00000001"
branch_labels: str | Sequence[str] | None = None
depends_on: str | Sequence[str] | None = None


def upgrade() -> None:
    op.drop_table("group_changes")


def downgrade() -> None:
    op.create_table(
        "group_changes",
        sa.Column("group_id", sa.String(), nullable=False),
        sa.Column("revision", sa.BigInteger(), nullable=False),
        sa.Column("entity_type", sa.String(), nullable=False),
        sa.Column("entity_id", sa.String(), nullable=False),
        sa.ForeignKeyConstraint(["group_id"], ["groups.id"]),
        sa.PrimaryKeyConstraint(
            "group_id", "revision", "entity_type", "entity_id", name="pk_group_changes"
        ),
    )
