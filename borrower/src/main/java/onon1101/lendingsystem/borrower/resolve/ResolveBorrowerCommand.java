package onon1101.lendingsystem.borrower.resolve;

import onon1101.lendingsystem.borrower.domain.LinkedUserId;
import onon1101.lendingsystem.borrower.domain.OwnerId;
import onon1101.lendingsystem.shared.command.Command;

import java.util.Objects;

@org.springframework.modulith.NamedInterface("contracts")
public record ResolveBorrowerCommand(
        OwnerId ownerId,
        LinkedUserId linkedUserId
) implements Command {

    public ResolveBorrowerCommand {
        Objects.requireNonNull(
                ownerId,
                "Owner ID must not be null."
        );

        Objects.requireNonNull(
                linkedUserId,
                "Linked user ID must not be null."
        );
    }
}
