public class AuthorizationService {

    // Check that the user and token belong to the same active session.
    public boolean isAuthenticated(
            User user,
            String token,
            SecurityTokenService tokenService) {

        if (user == null
                || user.email == null
                || user.email.isBlank()
                || token == null
                || token.isBlank()
                || tokenService == null) {
            return false;
        }

        String tokenOwnerEmail = tokenService.getUserEmail(token);

        return tokenOwnerEmail != null
                && user.email.equalsIgnoreCase(tokenOwnerEmail);
    }

    // Check that the signed-in user owns the requested records.
    public boolean canAccessRecords(
            User user,
            String token,
            SecurityTokenService tokenService,
            String recordOwnerEmail) {

        if (!isAuthenticated(user, token, tokenService)
                || recordOwnerEmail == null
                || recordOwnerEmail.isBlank()) {
            return false;
        }

        return user.email.equalsIgnoreCase(recordOwnerEmail);
    }
}
