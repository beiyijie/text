"""DeepSeek ChatModel with reasoning_content support for multi-turn conversations"""

import json as _json
from typing import Any, Dict, List, Optional
from langchain_openai import ChatOpenAI
from langchain_core.messages import AIMessage, BaseMessage, HumanMessage, SystemMessage, ToolMessage
from langchain_core.outputs import ChatGeneration, ChatResult

# DeepSeek thinking mode reserves tokens for reasoning_content.
# Without a high max_tokens, the reasoning budget exhausts the limit
# and the model produces empty content / no tool calls.
_DEFAULT_MAX_TOKENS = 16384


def _message_to_dict(msg: BaseMessage) -> Dict[str, Any]:
    """将 langchain 消息转为 DeepSeek API 兼容的 dict，保留 reasoning_content"""
    if isinstance(msg, SystemMessage):
        return {"role": "system", "content": msg.content}
    elif isinstance(msg, HumanMessage):
        return {"role": "user", "content": msg.content}
    elif isinstance(msg, AIMessage):
        d: Dict[str, Any] = {"role": "assistant", "content": msg.content or ""}
        if msg.additional_kwargs.get("reasoning_content"):
            d["reasoning_content"] = msg.additional_kwargs["reasoning_content"]
        if msg.tool_calls:
            d["tool_calls"] = [
                {
                    "id": tc["id"],
                    "type": "function",
                    "function": {
                        "name": tc["name"],
                        "arguments": _json.dumps(tc["args"], ensure_ascii=False) if isinstance(tc["args"], dict) else tc["args"],
                    },
                }
                for tc in msg.tool_calls
            ]
        return d
    elif isinstance(msg, ToolMessage):
        return {"role": "tool", "tool_call_id": msg.tool_call_id, "content": msg.content}
    else:
        return {"role": "user", "content": msg.content}


def _build_ai_message(raw_msg: Any) -> AIMessage:
    """从 OpenAI SDK 原始响应构建 AIMessage，包含 reasoning_content 和 tool_calls"""
    additional_kwargs: Dict[str, Any] = {}
    if hasattr(raw_msg, "reasoning_content") and raw_msg.reasoning_content:
        additional_kwargs["reasoning_content"] = raw_msg.reasoning_content

    tool_calls = []
    if hasattr(raw_msg, "tool_calls") and raw_msg.tool_calls:
        for tc in raw_msg.tool_calls:
            try:
                args = _json.loads(tc.function.arguments)
            except (_json.JSONDecodeError, TypeError):
                args = tc.function.arguments
            tool_calls.append({
                "name": tc.function.name,
                "args": args,
                "id": tc.id,
                "type": "tool_call",
            })

    ai_msg = AIMessage(
        content=raw_msg.content or "",
        additional_kwargs=additional_kwargs,
        tool_calls=tool_calls,
    )
    return ai_msg


class DeepSeekChatModel(ChatOpenAI):
    """支持 DeepSeek reasoning_content 回传的 ChatModel"""

    def _generate(
        self,
        messages: List[BaseMessage],
        stop: Optional[List[str]] = None,
        run_manager=None,
        **kwargs: Any,
    ) -> ChatResult:
        msg_dicts = [_message_to_dict(m) for m in messages]

        params = dict(self._default_params)
        if stop:
            params["stop"] = stop
        params.pop("model", None)
        params.pop("stream", None)
        params.setdefault("max_tokens", _DEFAULT_MAX_TOKENS)
        params.update(kwargs)

        model = self.model_name if hasattr(self, "model_name") and self.model_name else self.model
        response = self.client.create(
            model=model,
            messages=msg_dicts,
            **params,
        )

        choice = response.choices[0]
        ai_msg = _build_ai_message(choice.message)
        return ChatResult(generations=[ChatGeneration(message=ai_msg)])

    async def _agenerate(
        self,
        messages: List[BaseMessage],
        stop: Optional[List[str]] = None,
        run_manager=None,
        **kwargs: Any,
    ) -> ChatResult:
        msg_dicts = [_message_to_dict(m) for m in messages]

        params = dict(self._default_params)
        if stop:
            params["stop"] = stop
        params.pop("model", None)
        params.pop("stream", None)
        params.setdefault("max_tokens", _DEFAULT_MAX_TOKENS)
        params.update(kwargs)

        model = self.model_name if hasattr(self, "model_name") and self.model_name else self.model
        response = await self.async_client.chat.completions.create(
            model=model,
            messages=msg_dicts,
            **params,
        )

        choice = response.choices[0]
        ai_msg = _build_ai_message(choice.message)
        return ChatResult(generations=[ChatGeneration(message=ai_msg)])
