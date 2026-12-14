package onon1101.lendingsystem.user.domain;

/**
 * 借閱者領域規則例外。
 */
public class BorrowerDomainException extends  RuntimeException{

    public BorrowerDomainException(String message) {
        super(message);
    }
}
