package com.rahul.gamex.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.bind.support.SessionStatus;

@Controller
@RequestMapping("/home")
public class HomeController {

	// ✅ Main Home Page
	@GetMapping
	public String home(@SessionAttribute(required = false) String playername,
			@SessionAttribute(required = false) String playerId, Model model) {

		// System.out.println(playername + " " + playerId);

		if (playername == null || playerId == null) {
			return "redirect:/";
		}

		model.addAttribute("playername", playername);
		model.addAttribute("playerId", playerId);
		return "home";
	}

	// ✅ Lobby Page
	@GetMapping("/lobby")
	public String lobby(@RequestParam String mode, @SessionAttribute(required = false) String playername,
			@SessionAttribute(required = false) String playerId, Model model) {

		if (playername == null || playerId == null) {
			return "redirect:/";
		}

		model.addAttribute("mode", mode);
		model.addAttribute("playername", playername);
		model.addAttribute("playerId", playerId);
		return "lobby";
	}

	// ✅ Game Page
	@GetMapping("/game")
	public String game(@RequestParam String gameId, @RequestParam String mode,
	        @RequestParam(required = false) String lobbyId,
	        @SessionAttribute(required = false) String playername,
	        @SessionAttribute(required = false) String playerId,
	        Model model) {
		System.out.println(lobbyId);
	    if (playername == null || playerId == null) return "redirect:/";
	    model.addAttribute("gameId", gameId);
	    model.addAttribute("mode", mode);
	    model.addAttribute("lobbyId", lobbyId);  // ← add this
	    model.addAttribute("playername", playername);
	    model.addAttribute("playerId", playerId);
	    return switch (mode) {
	        case "ttt"   -> "ttt";
	        case "snake" -> "snake";
	        case "iLudo" -> "iLudo";
	        default      -> "game";
	    };
	}

	// ✅ Profile Page
	@GetMapping("/profile")
	public String profile(@SessionAttribute(required = false) String playername, Model model) {

		if (playername == null) {
			return "redirect:/";
		}

		model.addAttribute("playername", playername);
		return "profile";
	}

	// ✅ Logout
	@GetMapping("/logout")
	public String logout(SessionStatus status) {
		status.setComplete();
		return "redirect:/";
	}
}