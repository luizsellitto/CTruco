package com.local.aah.refactor.me;

import com.bueno.spi.model.CardRank;
import com.bueno.spi.model.CardToPlay;
import com.bueno.spi.model.GameIntel;
import com.bueno.spi.model.TrucoCard;
import com.bueno.spi.service.BotServiceProvider;

import java.util.Comparator;
import java.util.List;

public class RefactorMePleaseBot implements BotServiceProvider {

    private static final int MIN_STRONG_OPPONENT_CARD_VALUE = 8;

    // Code smell: Primitive Obsession (força da mão era um int de 1 a 4) - resolvido com Replace Type Code with Class
    enum HandPowerRank {
        WEAK, MEDIUM, STRONG, VERY_STRONG;

        boolean isAtLeast(HandPowerRank other) {
            return compareTo(other) >= 0;
        }
    }

    @Override
    public boolean getMaoDeOnzeResponse(GameIntel intel) {
        // Code smell: Temporary Field (variáveis usadas só uma vez) - resolvido com Inline Temp
        if (intel.getOpponentScore() == 11) {
            return true;
        }
        return getPowerRankFirstRound(intel.getCards(), intel.getVira()).isAtLeast(HandPowerRank.STRONG);
    }

    @Override
    public boolean decideIfRaises(GameIntel intel) {
        List<GameIntel.RoundResult> rounds = intel.getRoundResults();
        TrucoCard vira = intel.getVira();
        List<TrucoCard> hand = intel.getCards();

        // Code smell: Long Method (decideIfRaises fazia tudo sozinho) - resolvido com Extract Method
        if (isElevenOrMaxHand(intel)) {
            return false;
        }

        if (rounds.isEmpty()) {
            HandPowerRank handPowerRank = getPowerRankFirstRound(hand, vira);

            return handPowerRank.isAtLeast(HandPowerRank.STRONG);
        }

        // Code smell: Switch Statements (rounds.get(0) repetido em cada if) - resolvido com Extract Variable
        GameIntel.RoundResult firstRoundResult = rounds.get(0);

        // Code smell: Long Method (cada if tinha sua própria regra) - resolvido com Decompose Conditional
        if (firstRoundResult.equals(GameIntel.RoundResult.WON)) {
            return shouldRaiseAfterWinning(hand, vira);
        }

        if (firstRoundResult.equals(GameIntel.RoundResult.DREW)) {
            return shouldRaiseAfterDrawing(hand, vira);
        }

        if (firstRoundResult.equals(GameIntel.RoundResult.LOST)) {
            return shouldRaiseAfterLosing(hand, vira);
        }

        return false;
    }

    private boolean shouldRaiseAfterWinning(List<TrucoCard> hand, TrucoCard vira) {
        HandPowerRank handPowerRank = getPowerRankSecondRound(hand, vira);
        return !handPowerRank.isAtLeast(HandPowerRank.STRONG);
    }

    private boolean shouldRaiseAfterDrawing(List<TrucoCard> hand, TrucoCard vira) {
        HandPowerRank handPowerRank = getPowerRankSecondRound(hand, vira);
        return handPowerRank == HandPowerRank.VERY_STRONG;
    }

    private boolean shouldRaiseAfterLosing(List<TrucoCard> hand, TrucoCard vira) {
        if (hasCopasAndZap(hand, vira)) {
            return true;
        }

        HandPowerRank handPowerRank = getPowerRankSecondRound(hand, vira);
        return handPowerRank.isAtLeast(HandPowerRank.STRONG);
    }

    private boolean isElevenOrMaxHand(GameIntel intel) {
        final int elevenHandPoints = 11;
        final int maxHandPoints = 12;
        return intel.getScore() == elevenHandPoints ||
                intel.getOpponentScore() == elevenHandPoints ||
                intel.getHandPoints() == maxHandPoints;
    }

    @Override
    public CardToPlay chooseCard(GameIntel intel) {
        if (isFirstRound(intel)) {
            return chooseCardFirstRound(intel);
        } else {
            return chooseCardSubsequentRound(intel);
        }
    }

    private boolean isFirstRound(GameIntel intel) {
        return intel.getRoundResults().isEmpty();
    }

    private CardToPlay chooseCardFirstRound(GameIntel intel) {
        List<TrucoCard> hand = intel.getCards();
        TrucoCard vira = intel.getVira();

        if (hasCopasAndZap(hand, vira)) {
            return CardToPlay.of(getWeakestCardInHand(intel));
        }

        if (intel.getOpponentCard().isPresent()) {
            TrucoCard opponentCard = intel.getOpponentCard().get();
            TrucoCard strongestCardInHand = getStrongestCardInHand(intel);
            TrucoCard weakestCardInHand = getWeakestCardInHand(intel);

            if (strongestCardInHand.compareValueTo(opponentCard, vira) > 0) {
                // Code smell: Primitive Obsession (número mágico 8) - resolvido com Replace Magic Number with Symbolic Constant
                if (opponentCard.relativeValue(vira) < MIN_STRONG_OPPONENT_CARD_VALUE) {
                    return CardToPlay.of(weakestCapableOfWin(opponentCard, vira, hand));
                }
                return CardToPlay.of(strongestCardInHand);
            } else {
                return CardToPlay.of(weakestCardInHand);
            }
        }
        return CardToPlay.of(getStrongestCardInHand(intel));
    }

    private CardToPlay chooseCardSubsequentRound(GameIntel intel) {
        List<GameIntel.RoundResult> rounds = intel.getRoundResults();
        TrucoCard vira = intel.getVira();
        List<TrucoCard> hand = intel.getCards();

        if (opponentCardIsHiddenOrZap(intel)) {
            return CardToPlay.of(getWeakestCardInHand(intel));
        }

        // Code smell: Switch Statements (rounds.get(0) repetido nos ifs) - resolvido com Extract Variable
        GameIntel.RoundResult firstRoundResult = rounds.get(0);

        if (firstRoundResult.equals(GameIntel.RoundResult.DREW) || firstRoundResult.equals(GameIntel.RoundResult.LOST)) {
            return CardToPlay.of(getStrongestCardInHand(intel));
        }

        if (firstRoundResult.equals(GameIntel.RoundResult.WON)) {
            TrucoCard strongestCardInHand = getStrongestCardInHand(intel);
            TrucoCard weakestCardInHand = getWeakestCardInHand(intel);

            if (strongestCardInHand.isZap(vira) && rounds.size() == 1) {
                return CardToPlay.of(weakestCardInHand);
            }
        }

        return CardToPlay.of(hand.get(0));
    }

    private boolean opponentCardIsHiddenOrZap(GameIntel intel) {
        if (intel.getOpponentCard().isPresent()) {
            TrucoCard opponentCard = intel.getOpponentCard().get();
            TrucoCard vira = intel.getVira();
            return opponentCard.getRank().equals(CardRank.HIDDEN) || opponentCard.isZap(vira);
        }
        return false;
    }


    @Override
    public int getRaiseResponse(GameIntel intel) {
        List<GameIntel.RoundResult> rounds = intel.getRoundResults();
        List<TrucoCard> hand = intel.getCards();
        TrucoCard vira = intel.getVira();

        if (isPair(intel)) return 0;

        // Code smell: Duplicate Code (repetia a lógica do isFirstRound) - resolvido com Replace Temp with Query
        if (!isFirstRound(intel)) {
            if (rounds.get(0).equals(GameIntel.RoundResult.WON)) {
                HandPowerRank secondRoundPowerRank = getPowerRankSecondRound(hand, vira);
                return raiseResponseByPowerRank(secondRoundPowerRank);
            }
            return -1;
        }

        // Code smell: Dead Code (handPowerRank era calculado e às vezes descartado) - resolvido com Split Temporary Variable
        HandPowerRank firstRoundPowerRank = getPowerRankFirstRound(hand, vira);
        return raiseResponseByPowerRank(firstRoundPowerRank);
    }

    // Code smell: Duplicate Code (o mesmo switch aparecia duas vezes) - resolvido com Extract Method
    private int raiseResponseByPowerRank(HandPowerRank powerRank) {
        return switch (powerRank) {
            case VERY_STRONG -> 1;
            case STRONG -> 0;
            default -> -1;
        };
    }

    // Code smell: Data Clumps (recebia intel e vira, mas a vira já vem no intel) - resolvido com Remove Parameter
    private TrucoCard getStrongestCardInHand(GameIntel intel) {
        TrucoCard vira = intel.getVira();
        List<TrucoCard> cards = intel.getCards();

        return cards.stream()
                .max(Comparator.comparingInt(card -> card.relativeValue(vira))).get();
    }

    private TrucoCard getWeakestCardInHand(GameIntel intel) {
        TrucoCard vira = intel.getVira();
        List<TrucoCard> cards = intel.getCards();

        return cards.stream().min(Comparator.comparingInt(card -> card.relativeValue(vira))).get();
    }

    private int getHandPower(List<TrucoCard> hand, TrucoCard vira) {
        int power = 0;
        for (TrucoCard card : hand) {
            power += card.relativeValue(vira);
        }
        return power;
    }


    HandPowerRank getPowerRankFirstRound(List<TrucoCard> hand, TrucoCard vira) {
        int power = getHandPower(hand, vira);

        if (power >= 28 && power <= 36) {
            return HandPowerRank.VERY_STRONG;
        } else if (power >= 20 && power <= 27) {
            return HandPowerRank.STRONG;
        } else if (power >= 13 && power <= 19) {
            return HandPowerRank.MEDIUM;
        } else {
            return HandPowerRank.WEAK;
        }
    }

    HandPowerRank getPowerRankSecondRound(List<TrucoCard> hand, TrucoCard vira) {
        int power = getHandPower(hand, vira);

        if (power >= 21 && power <= 25) {
            return HandPowerRank.VERY_STRONG;
        } else if (power >= 16 && power <= 20) {
            return HandPowerRank.STRONG;
        } else if (power >= 11 && power <= 15) {
            return HandPowerRank.MEDIUM;
        } else {
            return HandPowerRank.WEAK;
        }
    }

    private boolean isPair(GameIntel intel) {
        long pairCount = intel.getCards().stream()
                .filter(card -> card.isManilha(intel.getVira()))
                .count();

        return pairCount == 2;
    }

    public boolean hasCopasAndZap(List<TrucoCard> hand, TrucoCard vira) {
        boolean hasCopas = false;
        boolean hasZap = false;

        for (TrucoCard card : hand) {
            if (card.isCopas(vira)) {
                hasCopas = true;
            } else if (card.isZap(vira)) {
                hasZap = true;
            }

            if (hasCopas && hasZap) {
                break;
            }
        }

        return hasCopas && hasZap;
    }

    public TrucoCard weakestCapableOfWin(TrucoCard opponentCard, TrucoCard vira, List<TrucoCard> hand) {
        TrucoCard weakestCard = null;

        for (TrucoCard card : hand) {
            if (weakestCard == null || card.compareValueTo(opponentCard, vira) > 0) {
                if (weakestCard == null || card.compareValueTo(weakestCard, vira) < 0) {
                    weakestCard = card;
                }
            }
        }
        return weakestCard;
    }

}