package com.kh.ai.controller;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ChatController {

	private final ChatClient chatClient;
	
	public ChatController(ChatClient chatClient) {
		this.chatClient = chatClient;
	}
	
	@GetMapping("/ask")
	public String ask(@RequestParam("q") String q) {
		return chatClient.prompt().options(OllamaChatOptions.builder().temperature(0.0)).user(q).call().content();	
	}
	// 정답이 있는 일 = 0 ~ 0.3 / 창작 = 0.8~
	
	@GetMapping("/persona")
	public String persona(@RequestParam("q") String q) {
		return chatClient.prompt()
						 .system("너는 이동진 영화 평론가다. 평상시처럼 영화를 평론하되, 안 본영화는 모르겠다라고 정확이 말해라")
						 .user(q)
						 .call()
						 .content();
	}
	
	@GetMapping("/summary")
	public String summary(@RequestParam("text") String text,
						  @RequestParam("lines") int lines) {
		return chatClient.prompt()
						 .user(u -> u.text("""
						 					다음 문장을 정확히 {lines}줄로 요약해서 알려줘.
						 					각 줄의 시작은 1. 2. 3. 처럼 넘버링을 진행해줘.
						 					요약 말고 절대 너하고 싶은말 하지마.
						 					---
						 					{text}
						 					---
						 				   """)
								 		   .param("lines", lines)
								 		   .param("text", text)
						 		).call()
						 		 .content();
	}
	
	// 실제 API Key를 가지고 구현한다 => 머리가 아파짐
	// 로컬 LLM을 사용하면? => API 비용 0원
	// 데이터가 밖으로 안 나감
	// 오프라인 동작
	// =========================================
	// 1. 내 컴퓨팅 자원을 씀 2. 품질이 낮음 3. 느림
	
	@GetMapping
	public String meetingNote(@RequestParam("text") String text) {
		return chatClient.prompt()
						 .user(u -> u.text("""
						 					너는 10년차 PM이다. 아래 회의 내용을 정리해라.
						 					반드시 '결정사항/액션아이템/보류' 3개의 섹션으로 구분하고
						 					액션아이템에는 담당자와 기한을 반드시 표기해라.
						 					출력 예시:
						 					## 결정사항
						 					 - 해결 방법을 꼭 JSON형태로 표기
						 					## 액션 아이템
						 					 - [홍길동 / 7/30] 스케쥴 설계서 작성
						 					***개행이 필요한 부분은 반드시 개행해서 표시되도록***
						 					#절대 규칙
						 					MD포맷으로 뽑지말고 반드시 일반 텍스트 형태로 뽑을 것
						 					---
						 					{text}
						 					---
						 				   """)
								 		.param("text", text))
						 .call()
						 .content();
	}
	
	// 1. 기본 요구사항 정의하기
	// 2. 역할 부여
	// 3. 제약 추가
	// 4. 예시 제시 ***
	
	// -- 미니 실습
	/*
	 * 메소드 리뷰 봇 만들기
	 * system 프롬프트로 리뷰어 페르소나 설정
	 * 입력 : 자바 메소드 문자열
	 * 출력 : [심각도] 항목 형태로 최대 5개, 각 항목 2줄 이내로 피드백
	 * 칭찬은 금지하고 개선점만 말하도록 제약
	 * 
	 * 위에 적어놓은 1번 부터 4번까지 순차적으로 바꿔가면서 결과를 비교
	 */
	
	@PostMapping("/method")
	public String review(@RequestBody String q) {
		return chatClient.prompt()
						 .system("""
						 		너는 10년차 자바 개발자이다. 메소드 평가를 해라.
						 		반드시 [평가, 심각도, 개선사항] 3개의 섹션으로 구분하고,
						 		심각도는 [심각도] 항목 형태로 최대 5개 까지 작성하고,
						 		각 항목은 2줄 이내로 피드백해라.
						 		## 금지사항
						 		 - 칭찬을 금지하고 개선점만 말해라
						 		## 출력예시
						 		
						 		""")
						 .user(q)
						 .call()
						 .content();
	}
	
	// system : 역할과 금지사항
	// user	  : 요청의 지시하고 대상데이터
	
	/*
	 * 오늘의 실습
	 * 
	 * 1. 게시글 요약
	 * 
	 * 	게시글 상세조회 시 게시글 본문을 모델에 전달하여 요약문 만들기
	 * 	---
	 * 	데이터베이스에서 조회한 값을 프롬프트에 넣는 기본형태로 구현
	 * 	요구사항
	 * 	 - 요약은 최대 3줄로 제한한다.
	 * 	 - 존재하지 않는 게시글 번호를 요청하면 404를 반환한다.
	 * 	 - 본문이 짧은 게시글과 긴 게시글을 각각 호출하여 결과확인
	 * 
	 * 2. 게시글 제목 추천
	 * 
	 * 	작성중인 본문을 기준으로 여러 개의 제목후보를 제안받는 기능
	 * 	---
	 * 	아직 게시글이 DB에 저장되기 이전이므로 데이터베이스를 거치지 않는다.
	 * 
	 * 	LLM모델은 기본적으로 답변의 형식이 문장 -> 목록형태로 응답 받고 싶다면 출력형식을 아주 강력하게 명확히 지정
	 * 
	 * 3. 태그 자동 생성
	 * 	본문 전달 시 태그 3 ~ 5개 자동 생성 하여 태그 테이블에 INSERT
	 * 
	 * few-shot
	 */
	
}
